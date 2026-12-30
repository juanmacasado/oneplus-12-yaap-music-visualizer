// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.audio;

import android.annotation.SuppressLint;
import android.content.Context;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.media.audiofx.Visualizer;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import io.github.juanmacasado.musicvisualizer.core.BassBeatDetector;
import io.github.juanmacasado.musicvisualizer.core.CaptureSession;
import io.github.juanmacasado.musicvisualizer.core.CaptureWatch;
import io.github.juanmacasado.musicvisualizer.core.CaptureWatch.Verdict;
import io.github.juanmacasado.musicvisualizer.core.Constants;
import io.github.juanmacasado.musicvisualizer.core.FftBands;
import io.github.juanmacasado.musicvisualizer.core.HapticsMode;
import io.github.juanmacasado.musicvisualizer.core.Options;
import io.github.juanmacasado.musicvisualizer.core.RetryGate;
import io.github.juanmacasado.musicvisualizer.log.ModuleLog;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Session 0 output FFT, never microphone PCM. All native calls are serialized on one looper.
 *
 * <p>Silence is not a failure: the capture stays open until the music is heard. When the system
 * delivers nothing, capture stops and tries again by itself after a delay, for as long as it is
 * wanted. {@link #stop} pauses capture and keeps this object, including that delay. {@link #close}
 * releases the thread and the audio observer.
 */
public final class PulseCapture {
    private static final long CHECK_MS = 6000, RETRY_MS = 30000;

    public interface Listener {
        void onBands(float[] bands);

        /** Capture works, but nothing has been heard yet. */
        void onSilence();

        /** No spectrum can be read; capture waits before trying again. */
        void onUnavailable(String reason);
    }

    private final Handler main;
    private final Context context;
    private final AudioManager manager;
    private final AudioManager.AudioPlaybackCallback playbackCallback;
    private final Runnable retarget;
    private Options activeOptions;
    private String player = "";
    private boolean preferSession, watching;
    private int routeSignature;
    private final Listener listener;
    private final HandlerThread thread = new HandlerThread(Constants.threadName("fft"));
    private final Handler audio;

    private record Frame(long generation, float[] bands) {}

    private final AtomicReference<Frame> latest = new AtomicReference<>();
    private final AtomicBoolean posted = new AtomicBoolean();
    private Visualizer visualizer; // audio looper only
    private volatile boolean requested, closed;
    private volatile long generation;
    private final RetryGate retry = new RetryGate(RETRY_MS); // main only
    private final Runnable again;
    private final CaptureWatch watch = new CaptureWatch(); // audio looper only
    private long lastFrame;
    private int[] edges; // audio looper only, cached per frame layout
    private int edgesLength, edgesRate, edgesCount;
    private int bars, fps;
    private HapticsMode haptics = HapticsMode.OFF;
    private final BassBeatDetector beats = new BassBeatDetector(); // audio looper only
    private final Vibrator vibrator;
    private final VibrationEffect tick =
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK);
    // Media usage: the system "Media vibration" switch turns these off.
    private final VibrationAttributes media =
            VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA);
    private float gain;

    public PulseCapture(Context context, Handler main, Listener listener) {
        this.context = context;
        this.main = main;
        this.listener = listener;
        manager = context.getSystemService(AudioManager.class);
        vibrator = context.getSystemService(Vibrator.class);
        deliver =
                () -> {
                    Frame frame = latest.getAndSet(null);
                    posted.set(false);
                    if (!closed && requested && frame != null && frame.generation() == generation)
                        listener.onBands(frame.bands());
                };
        thread.start();
        audio = new Handler(thread.getLooper());
        retarget =
                () -> {
                    if (!closed && requested && activeOptions != null) {
                        Options value = activeOptions;
                        String pkg = player;
                        stop();
                        start(value, pkg);
                    }
                };
        again =
                () -> {
                    if (!closed && !requested && activeOptions != null)
                        start(activeOptions, player);
                };
        playbackCallback =
                new AudioManager.AudioPlaybackCallback() {
                    @Override
                    public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> configs) {
                        int signature = configs.toString().hashCode();
                        if (signature == routeSignature) return;
                        routeSignature = signature;
                        main.removeCallbacks(retarget);
                        if (!closed) main.postDelayed(retarget, 250);
                    }
                };
        if (manager != null)
            try {
                manager.registerAudioPlaybackCallback(playbackCallback, main);
                watching = true;
            } catch (RuntimeException e) {
                ModuleLog.w("Audio route observer unavailable");
            }
    }

    private final Runnable deliver;

    public void start(Options options, String packageName) {
        if (closed) return;
        if (requested
                && bars == options.bars
                && fps == options.fps
                && gain == options.gain
                && preferSession == options.preferPlayerSession
                && haptics == options.haptics
                && player.equals(packageName)) return;
        long now = SystemClock.uptimeMillis();
        if (!retry.allows(now)) {
            // Starts by itself when the delay ends, with the latest options.
            activeOptions = options;
            player = packageName;
            main.removeCallbacks(again);
            main.postDelayed(again, retry.remaining(now));
            return;
        }
        stop();
        requested = true;
        bars = options.bars;
        fps = options.fps;
        gain = options.gain;
        preferSession = options.preferPlayerSession;
        haptics = options.haptics;
        player = packageName;
        activeOptions = options;
        long token = ++generation;
        audio.post(() -> {
            int session =
                    options.preferPlayerSession
                            ? SessionResolver.select(context, packageName)
                            : CaptureSession.OUTPUT_MIX;
            open(token, options, CaptureSession.startingAt(session), false);
        });
    }

    /** {@code silent} is whether silence was already reported. */
    private void open(long token, Options options, CaptureSession session, boolean silent) {
        if (closed || token != generation || !requested) return;
        release();
        Visualizer candidate = null;
        try {
            candidate = new Visualizer(session.id());
            check(candidate.setEnabled(false));
            int[] sizes = Visualizer.getCaptureSizeRange();
            int size = sizes[1];
            while (size > 1024 && size / 2 >= sizes[0]) size /= 2;
            check(candidate.setCaptureSize(size));
            check(candidate.setScalingMode(Visualizer.SCALING_MODE_NORMALIZED));
            watch.reset();
            lastFrame = 0;
            beats.reset();
            check(
                    candidate.setDataCaptureListener(
                            new Visualizer.OnDataCaptureListener() {
                                @Override
                                public void onWaveFormDataCapture(
                                        Visualizer v, byte[] data, int rate) {}

                                @Override
                                public void onFftDataCapture(Visualizer v, byte[] data, int rate) {
                                    if (closed || token != generation || !requested) return;
                                    if (v != visualizer) return; // queued before a switch
                                    watch.onDelivery();
                                    long now = SystemClock.uptimeMillis();
                                    if (options.haptics != HapticsMode.OFF
                                            && beats.onFrame(data, now)) vibrate();
                                    if (now - lastFrame < 1000 / options.fps) return;
                                    lastFrame = now;
                                    float[] frame = bands(data, rate, options);
                                    boolean signal = false;
                                    for (float value : frame) signal |= value > 0;
                                    if (watch.onFrame(signal)) {
                                        latest.set(new Frame(token, frame));
                                        if (posted.compareAndSet(false, true)) main.post(deliver);
                                    }
                                }
                            },
                            captureRate(options),
                            false,
                            true));
            check(candidate.setEnabled(true));
            if (token != generation || closed || !requested) {
                dispose(candidate);
                return;
            }
            visualizer = candidate;
            audio.postDelayed(() -> check(token, options, session, silent), CHECK_MS);
        } catch (RuntimeException | LinkageError e) {
            dispose(candidate);
            CaptureSession next = session.after(Verdict.DEAD);
            if (next != null && token == generation && !closed && requested)
                open(token, options, next, silent);
            else fail(token, e.getClass().getSimpleName());
        }
    }

    /** Runs while the capture is open. */
    private void check(long token, Options options, CaptureSession session, boolean silent) {
        if (closed || token != generation || !requested) return;
        Verdict verdict = watch.check();
        CaptureSession next = session.after(verdict);
        if (next == null) {
            release();
            fail(token, "No FFT frames");
            return;
        }
        boolean quiet = verdict == Verdict.SILENT;
        if (quiet && !silent)
            main.post(() -> {
                if (!closed && requested && token == generation) listener.onSilence();
            });
        if (next.equals(session))
            audio.postDelayed(() -> check(token, options, session, quiet), CHECK_MS);
        else open(token, options, next, quiet);
    }

    private float[] bands(byte[] data, int rate, Options options) {
        if (data == null) return new float[options.bars];
        if (edges == null
                || edgesLength != data.length
                || edgesRate != rate
                || edgesCount != options.bars) {
            edges = FftBands.edges(data.length, rate, options.bars);
            edgesLength = data.length;
            edgesRate = rate;
            edgesCount = options.bars;
        }
        return edges == null
                ? new float[options.bars]
                : FftBands.compute(data, edges, options.gain);
    }

    /** Haptics need at least 30 frames per second to catch short kicks. */
    private static int captureRate(Options options) {
        int perSecond =
                options.haptics == HapticsMode.OFF ? options.fps : Math.max(options.fps, 30);
        return Math.min(Visualizer.getMaxCaptureRate(), perSecond * 1000);
    }

    // Runs inside SystemUI, which holds VIBRATE; the settings app itself never vibrates.
    @SuppressLint("MissingPermission")
    private void vibrate() {
        if (vibrator == null || !vibrator.hasVibrator()) return;
        try {
            vibrator.vibrate(tick, media);
        } catch (RuntimeException e) {
            // The vibrator service can refuse a request; a missed tick is harmless.
        }
    }

    private static void check(int status) {
        if (status != Visualizer.SUCCESS)
            throw new IllegalStateException("Visualizer status=" + status);
    }

    private void fail(long token, String reason) {
        ModuleLog.w("FFT unavailable: " + reason);
        main.post(() -> {
            if (token == generation) {
                requested = false;
                retry.fail(SystemClock.uptimeMillis());
                latest.set(null);
                main.removeCallbacks(again);
                if (!closed) main.postDelayed(again, RETRY_MS);
                listener.onUnavailable(reason);
            }
        });
    }

    public void stop() {
        requested = false;
        generation++;
        latest.set(null);
        main.removeCallbacks(again);
        main.removeCallbacks(deliver);
        posted.set(false);
        if (!closed) audio.post(this::release);
    }

    private void release() {
        Visualizer old = visualizer;
        visualizer = null;
        dispose(old);
    }

    private static void dispose(Visualizer old) {
        if (old == null) return;
        try {
            old.setEnabled(false);
        } catch (RuntimeException ignored) {
        }
        try {
            old.setDataCaptureListener(null, 0, false, false);
        } catch (RuntimeException ignored) {
        }
        try {
            old.release();
        } catch (RuntimeException ignored) {
        }
    }

    public void close() {
        if (closed) return;
        stop();
        closed = true;
        main.removeCallbacks(retarget);
        if (watching && manager != null)
            try {
                manager.unregisterAudioPlaybackCallback(playbackCallback);
            } catch (RuntimeException ignored) {
            }
        audio.removeCallbacksAndMessages(null);
        audio.post(() -> {
            release();
            thread.quitSafely();
        });
    }
}
