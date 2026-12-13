package n7.glyphkaraoke.player

import android.service.notification.NotificationListenerService

/**
 * Exists only so the system lets the app see which song plays (`MediaSessionManager.getActiveSessions` needs an enabled
 * notification listener). It does not read, keep or answer any notification.
 */
class MediaListener : NotificationListenerService() {
    override fun onListenerConnected() = NowPlaying.refresh()
    override fun onListenerDisconnected() = NowPlaying.refresh()
}
