package com.wishreminder.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.wishreminder.app.data.ContactImporter
import com.wishreminder.app.data.Occasion
import com.wishreminder.app.data.OccasionType
import com.wishreminder.app.reminder.Messaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    occasions: List<Occasion>,
    onAdd: () -> Unit,
    onEdit: (Occasion) -> Unit,
    onSettings: () -> Unit,
    reload: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val sorted = remember(occasions) { occasions.sortedBy { it.daysUntil() } }

    fun runImport() {
        scope.launch {
            val added = withContext(Dispatchers.IO) { ContactImporter.import(ctx) }
            Toast.makeText(
                ctx,
                if (added > 0) "Imported $added occasion(s) from contacts"
                else "No new birthdays/anniversaries found in contacts",
                Toast.LENGTH_LONG,
            ).show()
            reload()
        }
    }

    val contactsPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) runImport()
        else Toast.makeText(ctx, "Contacts permission is needed to import", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🎉 Wish Reminder") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                actions = {
                    IconButton(onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            ctx, Manifest.permission.READ_CONTACTS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) runImport()
                        else contactsPermission.launch(Manifest.permission.READ_CONTACTS)
                    }) {
                        Icon(Icons.Default.AccountBox, contentDescription = "Import from contacts")
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        },
    ) { pad ->
        if (sorted.isEmpty()) {
            Box(
                Modifier
                    .padding(pad)
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "No birthdays or anniversaries yet.\n\nTap + to add one, or the contacts " +
                        "icon above to import them from your phone.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(pad)
                    .fillMaxSize(),
                contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(sorted, key = { it.id }) { o ->
                    OccasionCard(o, onClick = { onEdit(o) })
                }
            }
        }
    }
}

private val dateFormat = DateTimeFormatter.ofPattern("d MMM")

@Composable
private fun OccasionCard(o: Occasion, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val next = o.nextOccurrence()
    val days = o.daysUntil()
    val years = o.yearsOn(next)
    val detail = buildString {
        append(o.type.label).append(" • ").append(next.format(dateFormat))
        if (years != null) {
            append(" • ")
            append(
                if (o.type == OccasionType.BIRTHDAY) "turns $years"
                else "${Occasion.ordinal(years)} year"
            )
        }
    }

    Card(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(o.type.emoji, fontSize = 30.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        o.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(detail, style = MaterialTheme.typography.bodyMedium)
                    if (o.autoSms) {
                        Text(
                            "📩 Auto SMS on the day",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                DaysBadge(days)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                val hasPhone = o.phone.isNotBlank()
                TextButton(
                    enabled = hasPhone,
                    onClick = { Messaging.openWhatsApp(ctx, o.phone, o.formattedMessage(next)) },
                ) { Text("WhatsApp") }
                TextButton(
                    enabled = hasPhone,
                    onClick = { Messaging.openSms(ctx, o.phone, o.formattedMessage(next)) },
                ) { Text("SMS") }
            }
        }
    }
}

@Composable
private fun DaysBadge(days: Long) {
    val today = days == 0L
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (today) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (today) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            when (days) {
                0L -> "Today 🎉"
                1L -> "Tomorrow"
                else -> "in $days days"
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
