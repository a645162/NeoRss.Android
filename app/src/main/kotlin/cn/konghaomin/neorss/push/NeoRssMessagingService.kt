package cn.konghaomin.neorss.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives FCM messages. Data-only messages arriving while the app is in the
 * foreground are rendered locally; background notification messages are shown
 * by the system on the `neorss_entries` channel.
 */
class NeoRssMessagingService : FirebaseMessagingService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onRegistered(token: String) {
        scope.launch { PushManager.onTokenRefreshed(applicationContext, "fcm", token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: "NeoRss"
        val body = message.notification?.body ?: message.data["body"] ?: return
        val entryId = message.data["entryId"]?.toLongOrNull()
        val feedId = message.data["feedId"]?.toLongOrNull()
        Notifier.showEntryNotification(applicationContext, title, body, entryId, feedId)
    }
}
