package com.wishreminder.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wishreminder.app.data.AppSettings
import com.wishreminder.app.data.Occasion
import com.wishreminder.app.data.OccasionStore
import com.wishreminder.app.reminder.Notifier
import com.wishreminder.app.reminder.ReminderKind
import com.wishreminder.app.reminder.ReminderScheduler

@Composable
fun SettingsDialog(occasions: List<Occasion>, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val ctx = LocalContext.current
    val settings = remember { AppSettings(ctx) }
    var beforeMinutes by remember { mutableIntStateOf(settings.defaultBeforeMinutes) }
    var dayMinutes by remember { mutableIntStateOf(settings.defaultDayMinutes) }
    var applyToAll by remember { mutableStateOf(false) }
    var countryCode by remember { mutableStateOf(settings.countryCode) }
    val fullScreenAllowed = remember { Notifier.canUseFullScreen(ctx) }
    val exactAllowed = remember { ReminderScheduler.canScheduleExact(ctx) }
    val batteryFree = remember {
        ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)
    }

    fun open(action: String) {
        try {
            ctx.startActivity(Intent(action, Uri.parse("package:${ctx.packageName}")))
        } catch (e: Exception) {
            ctx.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Default pop-up times", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Before the day", Modifier.weight(1f))
                    OutlinedButton(onClick = { pickTime(ctx, beforeMinutes) { beforeMinutes = it } }) {
                        Text(Occasion.timeLabel(beforeMinutes))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("On the day", Modifier.weight(1f))
                    OutlinedButton(onClick = { pickTime(ctx, dayMinutes) { dayMinutes = it } }) {
                        Text(Occasion.timeLabel(dayMinutes))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = applyToAll, onCheckedChange = { applyToAll = it })
                    Text("Apply to everyone already saved", style = MaterialTheme.typography.bodyMedium)
                }

                OutlinedTextField(
                    value = countryCode,
                    onValueChange = { v -> countryCode = v.filter { it.isDigit() }.take(4) },
                    label = { Text("Default country code") },
                    prefix = { Text("+") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { Text("Used for WhatsApp when a number has no country code") },
                )

                HorizontalDivider()
                Text("Make pop-ups reliable", style = MaterialTheme.typography.titleSmall)
                if (!fullScreenAllowed && Build.VERSION.SDK_INT >= 34) {
                    TextButton(onClick = { open(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT) }) {
                        Text("Allow full-screen celebration pop-up")
                    }
                }
                if (!exactAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    TextButton(onClick = { open(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM) }) {
                        Text("Allow exact alarm timing")
                    }
                }
                if (!batteryFree) {
                    TextButton(onClick = { open(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS) }) {
                        Text("Don't let battery saver block reminders")
                    }
                }
                if (fullScreenAllowed && exactAllowed && batteryFree) {
                    Text(
                        "✅ All set – pop-ups will arrive on time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val sample = occasions.minByOrNull { it.daysUntil() }
                if (sample != null) {
                    TextButton(onClick = {
                        Notifier.notify(ctx, sample, ReminderKind.DAY, sample.nextOccurrence(), null)
                        Toast.makeText(ctx, "Test pop-up sent for ${sample.name}", Toast.LENGTH_SHORT).show()
                    }) { Text("Send a test pop-up") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                settings.defaultBeforeMinutes = beforeMinutes
                settings.defaultDayMinutes = dayMinutes
                settings.countryCode = countryCode.ifBlank { "91" }
                if (applyToAll) {
                    OccasionStore.save(
                        ctx,
                        OccasionStore.load(ctx).map {
                            it.copy(beforeMinutes = beforeMinutes, dayMinutes = dayMinutes)
                        },
                    )
                }
                ReminderScheduler.scheduleNext(ctx)
                onSaved()
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
