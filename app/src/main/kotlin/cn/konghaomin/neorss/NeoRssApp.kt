package cn.konghaomin.neorss

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import cn.konghaomin.neorss.data.NeoRssRepository
import cn.konghaomin.neorss.data.SessionStore

object AppGraph {
    lateinit var session: SessionStore
    lateinit var repo: NeoRssRepository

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
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory()) }
            .crossfade(true)
            .build()
}
