package cn.konghaomin.rss

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import cn.jpush.android.api.JPushInterface
import cn.konghaomin.rss.data.NeoRssRepository
import cn.konghaomin.rss.data.SessionStore
import cn.konghaomin.rss.push.PushManager
import kotlinx.coroutines.flow.MutableStateFlow

object AppGraph {
    lateinit var session: SessionStore
    lateinit var repo: NeoRssRepository

    /** Entry opened from a push notification tap; consumed once by navigation. */
    val openEntryId = MutableStateFlow<Long?>(null)

    fun init(context: Context) {
        if (::repo.isInitialized) return
        session = SessionStore(context)
        repo = NeoRssRepository(session)
    }
}

class NeoRssApp : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
        PushManager.init(this)
        // JPush unifies Huawei/Honor/Xiaomi/OPPO/vivo/Meizu system channels.
        // Initialised only when an appKey was supplied at build time; the SDK
        // never runs a persistent in-app service on our behalf.
        runCatching {
            if (cn.konghaomin.rss.BuildConfig.JPUSH_APPKEY.isNotBlank()) {
                JPushInterface.setDebugMode(cn.konghaomin.rss.BuildConfig.DEBUG)
                JPushInterface.init(this)
            }
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory()) }
            .crossfade(true)
            .build()
}
