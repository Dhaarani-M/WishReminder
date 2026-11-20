package com.wishreminder.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccountBox
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.wishreminder.app.data.ContactImporter
import com.wishreminder.app.data.Occasion
import com.wishreminder.app.reminder.Messaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ListScreen(
    occasions: List<Occasion>,
    onAdd: () -> Unit,
    onOpen: (Occasion) -> Unit,
    onSettings: () -> Unit,
    reload: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()
    val sorted = remember(occasions) { occasions.sortedBy { it.daysUntil() } }
    val todays = sorted.filter { it.daysUntil(today) == 0L }
    val byMonth = remember(sorted) { sorted.groupBy { YearMonth.from(it.nextOccurrence()) } }

    fun runImport() {
        scope.launch {
            val added = withContext(Dispatchers.IO) { ContactImporter.import(ctx) }
            Toast.makeText(
                ctx,
                if (added > 0) "Imported $added celebration(s) from contacts"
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
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(20.dp),
            )
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .padding(pad)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp),
        ) {
            item(key = "header") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 8.dp, top = 20.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Celebrations",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            summary(sorted),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            ctx, Manifest.permission.READ_CONTACTS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) runImport()
                        else contactsPermission.launch(Manifest.permission.READ_CONTACTS)
                    }) {
                        Icon(
                            Icons.Outlined.AccountBox,
                            contentDescription = "Import from contacts",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = onSettings) {
                        Icon(
                            Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (sorted.isEmpty()) {
                item(key = "empty") { EmptyState() }
            }

            items(todays, key = { "today-" + it.id }) { o ->
                TodayHero(o, onOpen = { onOpen(o) })
            }

            byMonth.forEach { (ym, list) ->
                stickyHeader(key = "month-$ym") {
                    val monthName = ym.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
                    SectionHeader(
                        title = if (ym.year == today.year) monthName else "$monthName ${ym.year}",
                        trailing = list.size.toString(),
                    )
                }
                items(list, key = { it.id }) { o ->
                    OccasionRow(o, onClick = { onOpen(o) })
                }
            }
        }
    }
}

private fun summary(sorted: List<Occasion>): String {
    if (sorted.isEmpty()) return "Never miss a special day"
    val next = sorted.first()
    val whenText = when (val d = next.daysUntil()) {
        0L -> "today"
        1L -> "tomorrow"
        else -> "in $d days"
    }
    val count = if (sorted.size == 1) "1 celebration" else "${sorted.size} celebrations"
    return "$count  ·  next: ${next.name} $whenText"
}

@Composable
private fun EmptyState() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("✨", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(16.dp))
        Text(
            "Your celebrations will appear here",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Tap Add to save a birthday or anniversary, or import them from your contacts.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TodayHero(o: Occasion, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val today = LocalDate.now()
    Box(
        Modifier
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(HeroBrush)
            .clickable(onClick = onOpen),
    ) {
        Confetti(Modifier.matchParentSize(), count = 30)
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(o, 64.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "TODAY ${o.type.emoji}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Ink.copy(alpha = 0.7f),
                    )
                    Text(
                        "${o.type.greeting}, ${o.name}",
                        style = MaterialTheme.typography.titleLarge,
                        color = Ink,
                    )
                    o.milestone(today)?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = Ink.copy(alpha = 0.8f))
                    }
                }
            }
            if (o.phone.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { Messaging.openWhatsApp(ctx, o.phone, o.formattedMessage(today)) },
                    colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Send wishes on WhatsApp") }
            }
        }
    }
}

@Composable
private fun OccasionRow(o: Occasion, onClick: () -> Unit) {
    val next = o.nextOccurrence()
    val days = o.daysUntil()
    val subtitle = listOfNotNull(o.type.label, o.milestone(next)).joinToString("  ·  ")

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.width(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    next.dayOfMonth.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    next.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Avatar(o, 48.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    o.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${o.type.emoji}  $subtitle",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Countdown(days)
        }
    }
}

@Composable
private fun Countdown(days: Long) {
    when (days) {
        0L -> Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Text(
                "Today",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        1L -> Text(
            "Tomorrow",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        else -> Column(horizontalAlignment = Alignment.End) {
            Text(
                days.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                "DAYS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
