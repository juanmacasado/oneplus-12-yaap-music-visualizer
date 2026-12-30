// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import io.github.juanmacasado.musicvisualizer.core.CaptureWatch.Verdict;
import org.junit.Test;

public final class CaptureWatchTest {
    private final CaptureWatch watch = new CaptureWatch();

    private boolean frame(boolean signal) {
        watch.onDelivery();
        return watch.onFrame(signal);
    }

    @Test
    public void aQuietIntroIsNotAFailure() {
        for (int i = 0; i < 100; i++) assertFalse(frame(false));
        assertEquals(Verdict.SILENT, watch.check());
        assertFalse(frame(true));
        assertFalse(frame(true));
        assertTrue(frame(true));
        assertEquals(Verdict.HEARD, watch.check());
    }

    @Test
    public void silenceAfterMusicKeepsTheCapture() {
        for (int i = 0; i < 3; i++) frame(true);
        watch.check();
        assertTrue(frame(false));
        assertEquals(Verdict.HEARD, watch.check());
    }

    @Test
    public void noFramesAreAFailureEvenAfterMusic() {
        assertEquals(Verdict.DEAD, watch.check());
        for (int i = 0; i < 3; i++) frame(true);
        assertEquals(Verdict.HEARD, watch.check());
        assertEquals(Verdict.DEAD, watch.check());
    }

    @Test
    public void aNewCaptureStartsOver() {
        for (int i = 0; i < 3; i++) frame(true);
        watch.reset();
        assertEquals(Verdict.DEAD, watch.check());
        assertFalse(frame(true));
    }
}
