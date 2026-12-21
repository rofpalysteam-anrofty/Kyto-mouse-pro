// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.service.notification.NotificationListenerService;

/**
 * Does nothing itself. Once the person allows "notification access" for the app, Android lets it look at the media sessions
 * (title, artist, picture, progress of the playing song), which the floating music player shows. Notifications are not read.
 */
public class MusicListener extends NotificationListenerService {
}
