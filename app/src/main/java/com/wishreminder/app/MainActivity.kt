package com.wishreminder.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.wishreminder.app.data.AppSettings
import com.wishreminder.app.data.Occasion
import com.wishreminder.app.data.OccasionStore
import com.wishreminder.app.reminder.Notifier
import com.wishreminder.app.reminder.ReminderEngine
import com.wishreminder.app.ui.CelebrationScreen
import com.wishreminder.app.ui.DetailScreen
import com.wishreminder.app.ui.EditorScreen
import com.wishreminder.app.ui.ListScreen
import com.wishreminder.app.ui.SettingsDialog
import com.wishreminder.app.ui.WishTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private var occasions by mutableStateOf<List<Occasion>>(emptyList())
    private var celebrate by mutableStateOf<Occasion?>(null)
    private var openId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Notifier.ensureChannel(this)
        openId = intent.getStringExtra(EXTRA_OPEN_ID)
        setContent {
            WishTheme {
                WishApp(
                    occasions = occasions,
                    openId = openId,
                    onOpenConsumed = { openId = null },
                    reload = ::reload,
                )
                celebrate?.let { o ->
                    Dialog(
                        onDismissRequest = ::closeCelebration,
                        properties = DialogProperties(usePlatformDefaultWidth = false),
                    ) {
                        CelebrationScreen(o, onClose = ::closeCelebration)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openId = intent.getStringExtra(EXTRA_OPEN_ID)
    }

    override fun onResume() {
        super.onResume()
        ReminderEngine.sync(this)
        reload()
        showCelebrationIfDue()
    }

    private fun reload() {
        occasions = OccasionStore.load(this)
    }

    private fun showCelebrationIfDue() {
        if (celebrate != null) return
        val settings = AppSettings(this)
        val today = LocalDate.now()
        celebrate = occasions.firstOrNull {
            it.daysUntil(today) == 0L && !settings.isCelebrated(it.id, today)
        }
    }

    private fun closeCelebration() {
        celebrate?.let { AppSettings(this).markCelebrated(it.id, LocalDate.now()) }
        celebrate = null
        showCelebrationIfDue()
    }

    companion object {
        private const val EXTRA_OPEN_ID = "open_occasion_id"

        fun openIntent(context: Context, id: String): Intent =
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_OPEN_ID, id)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
    }
}

@Composable
private fun WishApp(
    occasions: List<Occasion>,
    openId: String?,
    onOpenConsumed: () -> Unit,
    reload: () -> Unit,
) {
    val ctx = LocalContext.current
    var detailId by remember { mutableStateOf<String?>(null) }
    var editId by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(openId) {
        if (openId != null) {
            detailId = openId
            editId = null
            creating = false
            onOpenConsumed()
        }
    }

    fun afterChange() {
        ReminderEngine.sync(ctx)
        reload()
    }

    val editing = editId?.let { id -> occasions.firstOrNull { it.id == id } }
    val detail = detailId?.let { id -> occasions.firstOrNull { it.id == id } }

    when {
        creating || editing != null -> EditorScreen(
            initial = editing,
            onDone = {
                creating = false
                editId = null
                afterChange()
            },
            onDeleted = {
                creating = false
                editId = null
                detailId = null
                afterChange()
            },
        )
        detail != null -> DetailScreen(
            o = detail,
            onBack = { detailId = null },
            onEdit = { editId = detail.id },
            onChanged = { afterChange() },
        )
        else -> ListScreen(
            occasions = occasions,
            onAdd = { creating = true },
            onOpen = { detailId = it.id },
            onSettings = { showSettings = true },
            reload = { afterChange() },
        )
    }

    if (showSettings) {
        SettingsDialog(
            occasions = occasions,
            onDismiss = { showSettings = false },
            onSaved = { afterChange() },
        )
    }
}
