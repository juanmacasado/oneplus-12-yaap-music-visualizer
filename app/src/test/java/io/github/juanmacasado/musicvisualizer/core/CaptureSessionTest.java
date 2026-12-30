// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import io.github.juanmacasado.musicvisualizer.core.CaptureWatch.Verdict;
import org.junit.Test;

public final class CaptureSessionTest {
    private static final int PLAYER = 4321;
    private final CaptureSession player = CaptureSession.startingAt(PLAYER);
    private final CaptureSession mix = CaptureSession.startingAt(CaptureSession.OUTPUT_MIX);

    @Test
    public void staysWhereMusicIsHeard() {
        assertSame(player, player.after(Verdict.HEARD));
        assertSame(mix, mix.after(Verdict.HEARD));
        CaptureSession second = player.after(Verdict.SILENT);
        assertSame(second, second.after(Verdict.HEARD));
    }

    @Test
    public void aQuietIntroComesBackToThePlayer() {
        CaptureSession second = player.after(Verdict.SILENT);
        assertEquals(CaptureSession.OUTPUT_MIX, second.id());
        assertEquals(player, second.after(Verdict.SILENT));
    }

    @Test
    public void silenceKeepsTheOutputMixWhenItIsTheOnlyOne() {
        assertSame(mix, mix.after(Verdict.SILENT));
    }

    @Test
    public void aBrokenPlayerSessionIsNotTriedAgain() {
        CaptureSession fallback = player.after(Verdict.DEAD);
        assertEquals(CaptureSession.OUTPUT_MIX, fallback.id());
        assertSame(fallback, fallback.after(Verdict.SILENT));
    }

    @Test
    public void aBrokenOutputMixGivesUp() {
        assertNull(mix.after(Verdict.DEAD));
        assertNull(player.after(Verdict.SILENT).after(Verdict.DEAD));
    }
}
