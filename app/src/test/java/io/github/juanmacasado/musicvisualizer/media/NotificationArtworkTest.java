// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.juanmacasado.musicvisualizer.media;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import org.junit.Test;

public final class NotificationArtworkTest {
    @Test
    public void onlySecretNotificationsAreLeftOut() {
        assertTrue(NotificationArtwork.mayUse(Notification.VISIBILITY_PUBLIC));
        assertTrue(NotificationArtwork.mayUse(Notification.VISIBILITY_PRIVATE));
        assertFalse(NotificationArtwork.mayUse(Notification.VISIBILITY_SECRET));
    }
}
