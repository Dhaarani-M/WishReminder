package com.wishreminder.app

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.wishreminder.app.data.AppSettings
import com.wishreminder.app.data.Occasion
import com.wishreminder.app.data.OccasionStore
import com.wishreminder.app.reminder.Notifier
import com.wishreminder.app.ui.CelebrationScreen
import com.wishreminder.app.ui.WishTheme
import java.time.LocalDate

/** Shows the celebration pop-up, also over the lock screen when launched by a reminder. */
class CelebrationActivity : ComponentActivity() {
    private var occasion by mutableStateOf<Occasion?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        enableEdgeToEdge()
        if (!load(intent)) return
        setContent {
            WishTheme {
                occasion?.let { CelebrationScreen(it, onClose = { finish() }) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        load(intent)
    }

    private fun load(intent: Intent): Boolean {
        val id = intent.getStringExtra(EXTRA_ID)
        val o = id?.let { OccasionStore.find(this, it) }
        if (o == null) {
            finish()
            return false
        }
        occasion = o
        AppSettings(this).markCelebrated(o.id, LocalDate.now())
        Notifier.cancel(this, o)
        return true
    }

    companion object {
        private const val EXTRA_ID = "occasion_id"

        fun intent(context: Context, id: String): Intent =
            Intent(context, CelebrationActivity::class.java)
                .putExtra(EXTRA_ID, id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
