package com.wishreminder.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.wishreminder.app.data.Occasion
import com.wishreminder.app.data.OccasionStore
import com.wishreminder.app.reminder.Notifier
import com.wishreminder.app.reminder.ReminderEngine
import com.wishreminder.app.reminder.ReminderScheduler
import com.wishreminder.app.ui.EditorScreen
import com.wishreminder.app.ui.ListScreen
import com.wishreminder.app.ui.SettingsDialog
import com.wishreminder.app.ui.WishTheme

class MainActivity : ComponentActivity() {
    private var occasions by mutableStateOf<List<Occasion>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Notifier.ensureChannel(this)
        ReminderScheduler.scheduleNext(this)
        ReminderEngine.catchUpIfNeeded(this)
        setContent {
            WishTheme {
                WishApp(occasions = occasions, reload = ::reload)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    private fun reload() {
        occasions = OccasionStore.load(this)
    }
}

@Composable
private fun WishApp(occasions: List<Occasion>, reload: () -> Unit) {
    val ctx = LocalContext.current
    var editing by remember { mutableStateOf<Occasion?>(null) }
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

    if (creating || editing != null) {
        EditorScreen(
            initial = editing,
            onDone = {
                creating = false
                editing = null
                reload()
            },
        )
    } else {
        ListScreen(
            occasions = occasions,
            onAdd = { creating = true },
            onEdit = { editing = it },
            onSettings = { showSettings = true },
            reload = reload,
        )
    }

    if (showSettings) {
        SettingsDialog(onDismiss = { showSettings = false }, onChecked = reload)
    }
}
