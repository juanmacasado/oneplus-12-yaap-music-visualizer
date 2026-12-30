// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.core;

/**
 * Tells a silent capture, as in a quiet intro, from a broken one that delivers nothing. Not
 * thread-safe; use it from one thread.
 */
public final class CaptureWatch {
    /** What happened since the last {@link #check}. */
    public enum Verdict {
        /** Audio has been heard since the capture was opened, and frames keep coming. */
        HEARD,
        /** Frames arrive, but no audio has been heard yet. */
        SILENT,
        /** No frame arrived at all. */
        DEAD
    }

    static final int FRAMES_WITH_SIGNAL = 3;

    private int signals;
    private boolean delivered;

    /** A new capture was opened. */
    public void reset() {
        signals = 0;
        delivered = false;
    }

    /** The system delivered a frame, silent or not. */
    public void onDelivery() {
        delivered = true;
    }

    /** Takes a measured frame; returns whether enough audio has been heard to show the bars. */
    public boolean onFrame(boolean signal) {
        if (signal && signals < FRAMES_WITH_SIGNAL) signals++;
        return signals >= FRAMES_WITH_SIGNAL;
    }

    /** Judges the time since the last call and starts over. */
    public Verdict check() {
        boolean alive = delivered;
        delivered = false;
        if (!alive) return Verdict.DEAD;
        return signals >= FRAMES_WITH_SIGNAL ? Verdict.HEARD : Verdict.SILENT;
    }
}
