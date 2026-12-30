// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.core;

import android.annotation.SuppressLint;
import java.io.File;

/** What the ROM says about itself, readable before SystemUI has a context. */
public final class RomInfo {
    /** Declares the {@code org.lineageos.android} feature: "this is LineageOS". */
    private static final String LINEAGE = "/product/etc/permissions/org.lineageos.android.xml";

    private RomInfo() {}

    /**
     * The product and variant the ROM was built as, such as {@code infinity_guacamoleb-user}. Empty
     * when it cannot be read, which no supported ROM matches.
     */
    @SuppressLint("PrivateApi")
    public static String flavor() {
        try {
            Object value =
                    Class.forName("android.os.SystemProperties")
                            .getMethod("get", String.class)
                            .invoke(null, "ro.build.flavor");
            return value instanceof String flavor ? flavor : "";
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            return "";
        }
    }

    /** Whether the ROM is LineageOS or is based on it. */
    public static boolean isLineageBased() {
        try {
            return new File(LINEAGE).isFile();
        } catch (RuntimeException unreadable) {
            return false;
        }
    }
}
