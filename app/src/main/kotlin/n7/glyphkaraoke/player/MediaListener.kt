package n7.glyphkaraoke.player

import android.service.notification.NotificationListenerService

/**
 * Exists only so the system lets the app see which song plays (`MediaSessionManager.getActiveSessions` needs an enabled
 * notification listener). It does not read, keep or answer any notification.
 */
class MediaListener : NotificationListenerService() {
    override fun onListenerConnected() {
        NowPlaying.refresh()
        // the process is alive again (after a reboot or an update): the home-screen widget starts drawing
        n7.glyphkaraoke.widget.WidgetDriver.kick(this)
    }
    override fun onListenerDisconnected() = NowPlaying.refresh()
}
