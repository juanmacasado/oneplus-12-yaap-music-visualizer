// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.core;

import io.github.juanmacasado.musicvisualizer.core.CaptureWatch.Verdict;

/**
 * Which audio session to listen to. A silent player session can be a quiet intro or a session that
 * never carries its sound, and nothing tells them apart. So while both are silent, the capture
 * takes turns between the player and the output mix, and stays with the first one where music is
 * heard.
 *
 * @param id the session to open
 * @param other the session to try after a silence, or {@link #NONE}
 */
public record CaptureSession(int id, int other) {
    public static final int OUTPUT_MIX = 0;
    static final int NONE = -1;

    /**
     * @param player the session of the player, or {@link #OUTPUT_MIX} for the output mix alone
     */
    public static CaptureSession startingAt(int player) {
        return new CaptureSession(player, player == OUTPUT_MIX ? NONE : OUTPUT_MIX);
    }

    /** The session to listen to from now on; the same object to stay, or null to give up. */
    public CaptureSession after(Verdict verdict) {
        return switch (verdict) {
            case HEARD -> this;
            case SILENT -> other == NONE ? this : new CaptureSession(other, id);
            case DEAD -> id == OUTPUT_MIX ? null : new CaptureSession(OUTPUT_MIX, NONE);
        };
    }
}
