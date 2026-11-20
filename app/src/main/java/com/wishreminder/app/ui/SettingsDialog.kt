package com.wishreminder.app.ui

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wishreminder.app.data.AppSettings
import com.wishreminder.app.reminder.ReminderEngine
import com.wishreminder.app.reminder.ReminderScheduler
import java.util.Locale

@Composable
fun SettingsDialog(onDismiss: () -> Unit, onChecked: () -> Unit) {
    val ctx = LocalContext.current
    val settings = remember { AppSettings(ctx) }
    var hour by remember { mutableIntStateOf(settings.reminderHour) }
    var minute by remember { mutableIntStateOf(settings.reminderMinute) }
    var countryCode by remember { mutableStateOf(settings.countryCode) }
    val exactAllowed = remember { ReminderScheduler.canScheduleExact(ctx) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Daily reminder time", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = {
                    TimePickerDialog(
                        ctx,
                        { _, h, m -> hour = h; minute = m },
                        hour, minute, DateFormat.is24HourFormat(ctx),
                    ).show()
                }) {
                    Text(String.format(Locale.getDefault(), "%02d:%02d", hour, minute))
                }
                Text(
                    "Reminders arrive 1 day before and on the day at this time. " +
                        "Auto SMS is also sent at this time.",
                    style = MaterialTheme.typography.bodySmall,
                )

                OutlinedTextField(
                    value = countryCode,
                    onValueChange = { v -> countryCode = v.filter { it.isDigit() }.take(4) },
                    label = { Text("Default country code") },
                    prefix = { Text("+") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { Text("Used for WhatsApp when a number has no country code") },
                )

                if (!exactAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    TextButton(onClick = {
                        ctx.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${ctx.packageName}"),
                            )
                        )
                    }) { Text("Allow exact reminder timing") }
                }

                TextButton(onClick = {
                    ReminderEngine.runDailyCheck(ctx)
                    onChecked()
                    Toast.makeText(
                        ctx, "Checked: notifications shown for today & tomorrow", Toast.LENGTH_SHORT
                    ).show()
                }) { Text("Run reminder check now") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                settings.reminderHour = hour
                settings.reminderMinute = minute
                settings.countryCode = countryCode.ifBlank { "91" }
                ReminderScheduler.scheduleNext(ctx)
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
