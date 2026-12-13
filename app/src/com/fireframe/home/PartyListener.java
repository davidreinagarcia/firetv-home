package com.fireframe.home;

import android.service.notification.NotificationListenerService;

// Does nothing by itself. Android only lets an app read the active media sessions (what
// Spotify is playing) if it owns an enabled notification listener, so this is that hook.
// fireframe.sh party turns it on over adb.
public class PartyListener extends NotificationListenerService {
}
