package com.wishreminder.app.ui

import android.Manifest
import android.app.DatePickerDialog
import android.content.Intent
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.wishreminder.app.data.Occasion
import com.wishreminder.app.data.OccasionStore
import com.wishreminder.app.data.OccasionType
import com.wishreminder.app.reminder.Messaging
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(initial: Occasion?, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val now = remember { LocalDate.now() }

    var type by remember { mutableStateOf(initial?.type ?: OccasionType.BIRTHDAY) }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var day by remember { mutableIntStateOf(initial?.day ?: 0) }
    var month by remember { mutableIntStateOf(initial?.month ?: 0) }
    var pickedYear by remember { mutableIntStateOf(initial?.year ?: now.year) }
    var includeYear by remember { mutableStateOf(initial?.year != null) }
    var message by remember { mutableStateOf(initial?.message ?: OccasionType.BIRTHDAY.defaultMessage) }
    var autoSms by remember { mutableStateOf(initial?.autoSms ?: false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    BackHandler(onBack = onDone)

    // Picking a phone entry grants temporary read access to that row, so no permission is needed.
    val pickContact = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        ctx.contentResolver.query(
            uri, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null
        )?.use { c ->
            if (c.moveToFirst()) {
                c.getString(0)?.let { name = it }
                c.getString(1)?.let { phone = it }
            }
        }
    }

    val smsPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        autoSms = granted
        if (!granted) {
            Toast.makeText(ctx, "SMS permission is needed for auto-send", Toast.LENGTH_SHORT).show()
        }
    }

    val draft = if (day > 0) Occasion(
        name = name.trim().ifEmpty { "Name" },
        phone = phone,
        type = type,
        day = day,
        month = month,
        year = if (includeYear) pickedYear else null,
        message = message,
    ) else null

    fun save() {
        val trimmed = name.trim()
        error = when {
            trimmed.isEmpty() -> "Please enter a name"
            day == 0 -> "Please select the date"
            autoSms && phone.isBlank() -> "A phone number is required for auto SMS"
            else -> null
        }
        if (error != null) return
        val dateChanged = initial != null && (initial.day != day || initial.month != month)
        val base = initial ?: Occasion(name = trimmed, phone = "", type = type, day = day, month = month, message = "")
        OccasionStore.upsert(
            ctx,
            base.copy(
                name = trimmed,
                phone = phone.trim(),
                type = type,
                day = day,
                month = month,
                year = if (includeYear) pickedYear else null,
                message = message.ifBlank { type.defaultMessage },
                autoSms = autoSms,
                lastAutoSmsYear = if (dateChanged) 0 else base.lastAutoSmsYear,
            ),
        )
        onDone()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (initial == null) "Add occasion" else "Edit occasion") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (initial != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                },
            )
        },
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OccasionType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = {
                            if (message == type.defaultMessage) message = t.defaultMessage
                            type = t
                        },
                        label = { Text("${t.emoji} ${t.label}") },
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (type == OccasionType.ANNIVERSARY) "Name(s) e.g. Ravi & Priya" else "Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                trailingIcon = {
                    IconButton(onClick = {
                        pickContact.launch(Intent(Intent.ACTION_PICK, Phone.CONTENT_URI))
                    }) {
                        Icon(Icons.Default.Person, contentDescription = "Pick from contacts")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedButton(
                onClick = {
                    DatePickerDialog(
                        ctx,
                        { _, y, m, d ->
                            pickedYear = y
                            month = m + 1
                            day = d
                        },
                        pickedYear,
                        (if (month > 0) month else now.monthValue) - 1,
                        if (day > 0) day else now.dayOfMonth,
                    ).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.DateRange, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (day == 0) "Select date"
                    else buildString {
                        append(day).append(' ')
                        append(Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault()))
                        if (includeYear) append(' ').append(pickedYear)
                    }
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = includeYear, onCheckedChange = { includeYear = it })
                Text(
                    if (type == OccasionType.BIRTHDAY) "Birth year is known (show age)"
                    else "Wedding year is known (show years)"
                )
            }

            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Wish message") },
                minLines = 3,
                supportingText = { Text("Placeholders: {name}, {years}, {nth}") },
                modifier = Modifier.fillMaxWidth(),
            )

            if (draft != null) {
                Text("Preview", style = MaterialTheme.typography.labelLarge)
                Card(Modifier.fillMaxWidth()) {
                    Text(draft.formattedMessage(), Modifier.padding(12.dp))
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Auto-send SMS on the day", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Sends this wish automatically at the daily reminder time",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(
                    checked = autoSms,
                    onCheckedChange = { on ->
                        if (on && !Messaging.canSendSms(ctx)) {
                            smsPermission.launch(Manifest.permission.SEND_SMS)
                        } else {
                            autoSms = on
                        }
                    },
                )
            }

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(onClick = { save() }, modifier = Modifier.fillMaxWidth()) {
                Text("Save")
            }
        }
    }

    if (confirmDelete && initial != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${initial.name}?") },
            text = { Text("This ${initial.type.label.lowercase()} reminder will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    OccasionStore.delete(ctx, initial.id)
                    confirmDelete = false
                    onDone()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}
