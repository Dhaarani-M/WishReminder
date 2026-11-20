package com.wishreminder.app.ui

import android.Manifest
import android.app.DatePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wishreminder.app.data.AppSettings
import com.wishreminder.app.data.Occasion
import com.wishreminder.app.data.OccasionStore
import com.wishreminder.app.data.OccasionType
import com.wishreminder.app.data.PhotoStore
import com.wishreminder.app.data.SweetLines
import com.wishreminder.app.reminder.Messaging
import com.wishreminder.app.reminder.Notifier
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(initial: Occasion?, onDone: () -> Unit, onDeleted: () -> Unit) {
    val ctx = LocalContext.current
    val settings = remember { AppSettings(ctx) }
    val now = remember { LocalDate.now() }
    val id = remember { initial?.id ?: UUID.randomUUID().toString() }
    val usedLines = remember { OccasionStore.load(ctx).filter { it.id != id }.map { it.message } }

    var type by remember { mutableStateOf(initial?.type ?: OccasionType.BIRTHDAY) }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var day by remember { mutableIntStateOf(initial?.day ?: 0) }
    var month by remember { mutableIntStateOf(initial?.month ?: 0) }
    var pickedYear by remember { mutableIntStateOf(initial?.year ?: now.year) }
    var includeYear by remember { mutableStateOf(initial?.year != null) }
    var message by remember {
        mutableStateOf(initial?.message ?: SweetLines.pickUnique(OccasionType.BIRTHDAY, usedLines))
    }
    var avatarPath by remember { mutableStateOf(initial?.avatarPath) }
    var remindBefore by remember { mutableStateOf(initial?.remindBefore ?: true) }
    var beforeDays by remember { mutableIntStateOf(initial?.beforeDays ?: 1) }
    var beforeMinutes by remember { mutableIntStateOf(initial?.beforeMinutes ?: settings.defaultBeforeMinutes) }
    var remindOnDay by remember { mutableStateOf(initial?.remindOnDay ?: true) }
    var dayMinutes by remember { mutableIntStateOf(initial?.dayMinutes ?: settings.defaultDayMinutes) }
    var autoSms by remember { mutableStateOf(initial?.autoSms ?: false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun isUnusedAvatar(path: String?): Boolean =
        path != null && path != initial?.avatarPath && initial?.photos?.none { it.path == path } != false

    fun cancel() {
        if (initial == null) PhotoStore.deleteAll(ctx, id)
        else if (isUnusedAvatar(avatarPath)) avatarPath?.let { PhotoStore.delete(it) }
        onDone()
    }

    BackHandler(onBack = { cancel() })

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

    val pickAvatar = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val path = PhotoStore.import(ctx, id, uri)
            if (path != null) {
                if (isUnusedAvatar(avatarPath)) avatarPath?.let { PhotoStore.delete(it) }
                avatarPath = path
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
        id = id,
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
        val base = initial ?: Occasion(id = id, name = trimmed, phone = "", type = type, day = day, month = month, message = "")
        val oldAvatar = initial?.avatarPath
        if (oldAvatar != null && oldAvatar != avatarPath && initial?.photos?.none { it.path == oldAvatar } != false) {
            PhotoStore.delete(oldAvatar)
        }
        OccasionStore.upsert(
            ctx,
            base.copy(
                name = trimmed,
                phone = phone.trim(),
                type = type,
                day = day,
                month = month,
                year = if (includeYear) pickedYear else null,
                message = message.ifBlank { SweetLines.pickUnique(type, usedLines) },
                autoSms = autoSms,
                lastAutoSmsYear = if (dateChanged) 0 else base.lastAutoSmsYear,
                avatarPath = avatarPath,
                remindBefore = remindBefore,
                beforeDays = beforeDays,
                beforeMinutes = beforeMinutes,
                remindOnDay = remindOnDay,
                dayMinutes = dayMinutes,
            ),
        )
        onDone()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (initial == null) "New celebration" else "Edit celebration",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(onClick = { cancel() }) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel")
                    }
                },
                actions = {
                    if (initial != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete")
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
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AvatarImage(
                    path = avatarPath,
                    initials = draft?.initials ?: name.take(1).uppercase().ifEmpty { "+" },
                    size = 104.dp,
                    modifier = Modifier.clickable {
                        pickAvatar.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                )
                Row {
                    TextButton(onClick = {
                        pickAvatar.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text(if (avatarPath == null) "Add photo" else "Change photo") }
                    if (avatarPath != null) {
                        TextButton(onClick = {
                            if (isUnusedAvatar(avatarPath)) avatarPath?.let { PhotoStore.delete(it) }
                            avatarPath = null
                        }) { Text("Remove") }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OccasionType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = {
                            if (t != type && SweetLines.isStock(message)) {
                                message = SweetLines.pickUnique(t, usedLines)
                            }
                            type = t
                        },
                        label = { Text("${t.emoji}  ${t.label}") },
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (type == OccasionType.ANNIVERSARY) "Name(s), e.g. Ravi & Priya" else "Name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone number") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                trailingIcon = {
                    IconButton(onClick = {
                        try {
                            pickContact.launch(Intent(Intent.ACTION_PICK, Phone.CONTENT_URI))
                        } catch (e: ActivityNotFoundException) {
                            Toast.makeText(ctx, "No contacts app found", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(Icons.Outlined.Person, contentDescription = "Pick from contacts")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            FieldLabel("Date")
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
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.DateRange, contentDescription = null)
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
                    else "Wedding year is known (show years)",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            FieldLabel("Reminders")
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToggleRow(
                        title = "Remind me before",
                        subtitle = "A pop-up so you can get ready",
                        checked = remindBefore,
                        onChange = { remindBefore = it },
                    )
                    if (remindBefore) {
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(1, 2, 3, 7).forEach { n ->
                                FilterChip(
                                    selected = beforeDays == n,
                                    onClick = { beforeDays = n },
                                    label = { Text(Occasion.daysLabel(n)) },
                                )
                            }
                        }
                        OutlinedButton(onClick = { pickTime(ctx, beforeMinutes) { beforeMinutes = it } }) {
                            Text("⏰  at ${Occasion.timeLabel(beforeMinutes)}")
                        }
                    }

                    ToggleRow(
                        title = "Celebration pop-up on the day",
                        subtitle = "Full-screen wish pop-up, like an alarm",
                        checked = remindOnDay,
                        onChange = { remindOnDay = it },
                    )
                    if (remindOnDay) {
                        OutlinedButton(onClick = { pickTime(ctx, dayMinutes) { dayMinutes = it } }) {
                            Text("⏰  at ${Occasion.timeLabel(dayMinutes)}")
                        }
                    }

                    ToggleRow(
                        title = "Auto-send SMS on the day",
                        subtitle = "Sends the wish automatically at the on-the-day time",
                        checked = autoSms,
                        onChange = { on ->
                            if (on && !Messaging.canSendSms(ctx)) {
                                smsPermission.launch(Manifest.permission.SEND_SMS)
                            } else {
                                autoSms = on
                            }
                        },
                    )
                }
            }

            FieldLabel("Wish message")
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                minLines = 3,
                shape = RoundedCornerShape(16.dp),
                supportingText = { Text("Placeholders: {name}, {years}, {nth}") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = {
                    message = SweetLines.pickUnique(type, usedLines, exclude = message)
                }) { Text("✨ Another sweet line") }
            }

            if (draft != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        draft.formattedMessage(),
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(
                onClick = { save() },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) { Text("Save") }
            Spacer(Modifier.height(32.dp))
        }
    }

    if (confirmDelete && initial != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${initial.name}?") },
            text = { Text("The reminder and all saved photos for this celebration will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    Notifier.cancel(ctx, initial)
                    OccasionStore.delete(ctx, initial.id)
                    confirmDelete = false
                    onDeleted()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
