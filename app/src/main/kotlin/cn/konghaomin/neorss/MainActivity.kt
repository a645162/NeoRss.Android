package cn.konghaomin.neorss

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent { AppRoot() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val entryId = intent?.getLongExtra(EXTRA_ENTRY_ID, -1L) ?: -1L
        if (entryId > 0) {
            AppGraph.openEntryId.value = entryId
        }
    }

    companion object {
        const val EXTRA_ENTRY_ID = "entry_id"
        const val EXTRA_FEED_ID = "feed_id"

        fun entryIntent(context: Context, entryId: Long?, feedId: Long?): Intent =
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (entryId != null) putExtra(EXTRA_ENTRY_ID, entryId)
                if (feedId != null) putExtra(EXTRA_FEED_ID, feedId)
            }
    }
}
