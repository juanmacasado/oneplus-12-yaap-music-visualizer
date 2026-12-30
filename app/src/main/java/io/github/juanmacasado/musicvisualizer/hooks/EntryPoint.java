// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.hooks;

import static io.github.juanmacasado.musicvisualizer.hooks.SystemUiContract.*;

import android.content.pm.ApplicationInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import io.github.juanmacasado.musicvisualizer.config.StatusReporter;
import io.github.juanmacasado.musicvisualizer.core.Constants;
import io.github.juanmacasado.musicvisualizer.core.ModuleStatus.State;
import io.github.juanmacasado.musicvisualizer.core.RomInfo;
import io.github.juanmacasado.musicvisualizer.core.StartupGuard;
import io.github.juanmacasado.musicvisualizer.core.Target;
import io.github.juanmacasado.musicvisualizer.log.ModuleLog;
import io.github.libxposed.api.XposedModule;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Listed in {@code META-INF/xposed/java_init.list}; written for libxposed API 101. */
public final class EntryPoint extends XposedModule {
    // The framework constructs this entry point before a main Looper exists.
    private Handler main;
    private final List<HookHandle> hooks = new ArrayList<>();
    private VisualizerRuntime runtime;
    private ViewGroup pendingRoot;
    private Object window, scrim, udfps, mediaManager;
    private boolean finger, installed;
    private volatile boolean disabled;
    private String[] windowGuards;
    private String processName = "", modulePath = "";
    private StatusReporter status;

    @Override
    public void onModuleLoaded(ModuleLoadedParam param) {
        processName = param.getProcessName();
    }

    @Override
    public void onPackageReady(PackageReadyParam p) {
        // SystemUI loads other packages too, and has processes besides the main one.
        if (installed
                || !Constants.SYSTEMUI_PACKAGE.equals(p.getPackageName())
                || !Constants.SYSTEMUI_PACKAGE.equals(processName)) return;
        installed = true;
        String path = getModuleApplicationInfo().sourceDir;
        if (path != null) modulePath = path;
        Target target =
                Target.find(
                        Build.VERSION.SDK_INT,
                        Build.FINGERPRINT,
                        RomInfo.flavor(),
                        RomInfo.isLineageBased());
        if (target == null) {
            ModuleLog.i("Unsupported ROM or device; no hooks installed");
            return;
        }
        ModuleLog.i(
                getFrameworkName()
                        + " "
                        + getFrameworkVersion()
                        + ", Xposed API "
                        + getApiVersion());
        ModuleLog.i(
                target.phone()
                        + ", "
                        + (target.rom().isEmpty() ? "LineageOS-based" : target.rom())
                        + (target.tested() ? "" : "; not tested yet"));
        StartupGuard guard = startupGuard(p.getApplicationInfo());
        boolean mayRun = guard.begin();
        status = new StatusReporter(modulePath, guard);
        status.start(mayRun ? State.WAITING : State.PAUSED);
        if (!mayRun) {
            ModuleLog.w("SystemUI restarted repeatedly; paused, no hooks installed");
            return;
        }
        try {
            // Verifies every class, field and method in SystemUiContract before any hook exists.
            ContractVerifier.Verified contract =
                    ContractVerifier.verify(p.getClassLoader(), Build.VERSION.SDK_INT);
            windowGuards = contract.windowGuards();
            Class<?> windowClass = contract.type(WINDOW);
            Class<?> mediaClass = contract.type(MEDIA);
            Class<?> scrimClass = contract.type(SCRIM);
            Class<?> udfpsClass = contract.type(UDFPS);
            for (String key : List.of(WINDOW_ROOT, SHADE_ROOT)) {
                Class<?> root = contract.type(key);
                if (root != null && !ViewGroup.class.isAssignableFrom(root))
                    throw new ReflectiveOperationException("Unexpected shade root");
            }
            Method apply = contract.method(WINDOW, APPLY);
            Method rootAttach = contract.method(WINDOW_ROOT, ATTACHED);
            Method shadeRootAttach = contract.method(SHADE_ROOT, ATTACHED);
            Method mediaUpdate = contract.method(MEDIA, MEDIA_UPDATE);
            Method scrimUpdate = contract.method(SCRIM, UPDATE_SCRIMS);
            Method scrimApply = contract.method(SCRIM, APPLY_AND_DISPATCH);
            Method fingerDown = contract.method(UDFPS, FINGER_DOWN);
            Method fingerUp = contract.method(UDFPS, FINGER_UP);
            // Verify everything before registering any callback; partial registration is rolled
            // back.
            watch(
                    apply,
                    q -> {
                        window = q.getThisObject();
                        if (runtime != null) runtime.state(q.getArg(0));
                        else if (Reflect.get(window, ROOT_VIEW) instanceof ViewGroup root)
                            queueAttach(root);
                    },
                    true);
            Signal attached =
                    q -> {
                        queueAttach((ViewGroup) q.getThisObject());
                    };
            if (rootAttach != null) watch(rootAttach, attached, false);
            if (shadeRootAttach != null) watch(shadeRootAttach, attached, false);
            if (mediaUpdate != null)
                observe(
                        mediaUpdate,
                        owner -> {
                            mediaManager = owner;
                            updateMedia();
                        });
            Signal scrimChanged =
                    q -> {
                        scrim = q.getThisObject();
                        if (runtime != null) runtime.scrim(scrim);
                    };
            watch(scrimUpdate, scrimChanged, true);
            watch(scrimApply, scrimChanged, true);
            watch(
                    fingerDown,
                    q -> {
                        udfps = q.getThisObject();
                        finger = true;
                        updateUdfps();
                    },
                    true);
            watch(
                    fingerUp,
                    q -> {
                        udfps = q.getThisObject();
                        finger = Reflect.bool(udfps, FINGER_DOWN_FIELD);
                        updateUdfps();
                    },
                    false);
            constructors(
                    windowClass,
                    owner -> {
                        window = owner;
                        updateState();
                    });
            constructors(
                    mediaClass,
                    owner -> {
                        mediaManager = owner;
                        updateMedia();
                    });
            constructors(
                    scrimClass,
                    owner -> {
                        scrim = owner;
                        if (runtime != null) runtime.scrim(scrim);
                    });
            constructors(
                    udfpsClass,
                    owner -> {
                        udfps = owner;
                        finger = Reflect.bool(udfps, FINGER_DOWN_FIELD);
                        updateUdfps();
                    });
            // Sensor geometry can change after display-mode/resolution updates.
            for (Method m : udfpsClass.getDeclaredMethods())
                if (m.getName().equals(UPDATE_OVERLAY_PARAMS))
                    watch(
                            m,
                            q -> {
                                udfps = q.getThisObject();
                                updateUdfps();
                            },
                            false);
            ModuleLog.i("Hooks registered; features default OFF; runtime unvalidated");
        } catch (Throwable e) {
            if (e instanceof ReflectiveOperationException) status.stopped(State.INCOMPATIBLE, e);
            disable(e);
            unhookAll();
        }
    }

    /**
     * The count lives in SystemUI's device-protected storage, readable before the first unlock. The
     * module's path changes with every install and the build time with every OTA.
     */
    private StartupGuard startupGuard(ApplicationInfo systemUi) {
        String data = systemUi.deviceProtectedDataDir;
        File file = data == null ? null : new File(data, "files/oneplus-music-visualizer.startup");
        return new StartupGuard(file, modulePath + " " + Build.TIME);
    }

    private void queueAttach(ViewGroup root) {
        if (disabled || runtime != null || pendingRoot == root) return;
        pendingRoot = root;
        main.post(() -> {
            if (pendingRoot != root) return;
            pendingRoot = null;
            try {
                attach(root);
            } catch (Throwable error) {
                disable(error);
            }
        });
    }

    private void attach(ViewGroup root) {
        if (disabled
                || !root.isAttachedToWindow()
                || root.getDisplay() == null
                || root.getDisplay().getDisplayId() != android.view.Display.DEFAULT_DISPLAY) return;
        if (runtime != null && !runtime.isClosed()) return;
        VisualizerRuntime next = new VisualizerRuntime(root, windowGuards, this::disable, status);
        runtime = next;
        ModuleLog.i("SystemUI root attached; waiting for configuration");
        root.addOnAttachStateChangeListener(
                new View.OnAttachStateChangeListener() {
                    @Override
                    public void onViewAttachedToWindow(View v) {}

                    @Override
                    public void onViewDetachedFromWindow(View v) {
                        root.removeOnAttachStateChangeListener(this);
                        next.close();
                        if (runtime == next) runtime = null;
                    }
                });
        updateState();
        if (scrim != null) next.scrim(scrim);
        updateUdfps();
        updateMedia();
    }

    private void updateState() {
        if (runtime == null || window == null) return;
        try {
            runtime.state(Reflect.get(window, CURRENT_STATE));
        } catch (Throwable e) {
            disable(e);
        }
    }

    private void updateUdfps() {
        if (runtime != null && udfps != null) runtime.udfps(udfps, finger);
    }

    private void updateMedia() {
        if (runtime != null && mediaManager != null) runtime.mediaSource(mediaManager);
    }

    private void disable(Throwable e) {
        if (disabled) return;
        disabled = true;
        ModuleLog.e("Disabled for this SystemUI process", e);
        status.stopped(State.STOPPED, e);
        VisualizerRuntime failed = runtime;
        runtime = null;
        if (failed != null)
            try {
                failed.hideNow();
            } catch (Throwable ignored) {
            }
        Handler dispatcher = main;
        if (dispatcher == null) return;
        dispatcher.post(() -> {
            try {
                if (failed != null) failed.close();
            } catch (Throwable closeError) {
                ModuleLog.e("Cleanup failed", closeError);
            } finally {
                unhookAll();
            }
        });
    }

    private void unhookAll() {
        for (HookHandle hook : hooks)
            try {
                hook.unhook();
            } catch (Throwable ignored) {
            }
        hooks.clear();
    }

    /** Reads a SystemUI signal on its main thread. The chain is only valid during the call. */
    private interface Signal {
        void run(Chain q) throws Throwable;
    }

    private void dispatch(Signal signal, Chain q, Throwable error) {
        if (disabled) return;
        Looper mainLooper = Looper.getMainLooper();
        if (mainLooper == null) return;
        // Security signals may only mutate the UI synchronously on SystemUI's main looper.
        if (Looper.myLooper() != mainLooper) {
            Executable method = q.getExecutable();
            String name = method.getDeclaringClass().getSimpleName() + "." + method.getName();
            new Handler(mainLooper)
                    .post(() ->
                            disable(new IllegalStateException("Unexpected hook thread: " + name)));
            return;
        }
        if (main == null) main = new Handler(mainLooper);
        if (error != null) {
            disable(error);
            return;
        }
        try {
            signal.run(q);
        } catch (Throwable e) {
            disable(e);
        }
    }

    private void watch(Method method, Signal signal, boolean before) {
        Interceptor.Observer observer = (q, error) -> dispatch(signal, q, error);
        register(method, new Interceptor(before ? observer : null, observer));
    }

    private void register(Executable target, Interceptor interceptor) {
        // Should the interceptor itself fail, SystemUI's own call must still go through.
        hooks.add(hook(target).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(interceptor));
    }

    private interface OwnerObserver {
        void accept(Object owner) throws Throwable;
    }

    private Interceptor observation(OwnerObserver observer) {
        return new Interceptor(
                null,
                (q, failure) -> {
                    if (failure != null) return;
                    Looper mainLooper = Looper.getMainLooper();
                    if (mainLooper == null) return;
                    // The chain belongs to the framework. Only retain the owner.
                    Object owner = q.getThisObject();
                    Runnable deliver =
                            () -> {
                                if (disabled) return;
                                if (main == null) main = new Handler(mainLooper);
                                try {
                                    observer.accept(owner);
                                } catch (Throwable error) {
                                    disable(error);
                                }
                            };
                    if (Looper.myLooper() == mainLooper) deliver.run();
                    else new Handler(mainLooper).post(deliver);
                });
    }

    private void observe(Method method, OwnerObserver observer) {
        register(method, observation(observer));
    }

    private void constructors(Class<?> type, OwnerObserver observer) {
        Interceptor interceptor = observation(observer);
        for (Constructor<?> c : type.getDeclaredConstructors()) register(c, interceptor);
    }
}
