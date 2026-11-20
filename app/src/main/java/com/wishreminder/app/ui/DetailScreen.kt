package com.wishreminder.app.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.wishreminder.app.data.Occasion
import com.wishreminder.app.data.OccasionStore
import com.wishreminder.app.data.Photo
import com.wishreminder.app.data.PhotoStore
import com.wishreminder.app.data.SweetLines
import com.wishreminder.app.reminder.Messaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val longDate = DateTimeFormatter.ofPattern("d MMMM")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(o: Occasion, onBack: () -> Unit, onEdit: () -> Unit, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val next = o.nextOccurrence()
    val days = o.daysUntil()
    val message = o.formattedMessage(next)
    val latestPhoto = o.photos.maxByOrNull { it.addedAt }
    var viewing by remember { mutableStateOf<Photo?>(null) }

    BackHandler(onBack = onBack)

    val pickPhotos = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val paths = withContext(Dispatchers.IO) {
                uris.mapNotNull { PhotoStore.import(ctx, o.id, it) }
            }
            val fresh = OccasionStore.find(ctx, o.id) ?: return@launch
            val nowMs = System.currentTimeMillis()
            val year = LocalDate.now().year
            OccasionStore.upsert(
                ctx,
                fresh.copy(
                    photos = fresh.photos + paths.mapIndexed { i, p -> Photo(p, year, nowMs + i) },
                    avatarPath = fresh.avatarPath ?: paths.firstOrNull(),
                ),
            )
            Toast.makeText(ctx, "Saved ${paths.size} photo(s) to memories", Toast.LENGTH_SHORT).show()
            onChanged()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {},
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = "Edit",
                            tint = MaterialTheme.colorScheme.primary,
                        )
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Avatar(o, 128.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                o.name,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${o.type.emoji}  ${o.type.label}  ·  ${next.format(longDate)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            o.milestone(next)?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Text(
                    when (days) {
                        0L -> "🎉  Today is the day!"
                        1L -> "Tomorrow"
                        else -> "In $days days"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            Spacer(Modifier.height(24.dp))
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 4.dp)) {
                    Text("“", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        message,
                        style = MaterialTheme.typography.bodyLarge,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            val others = OccasionStore.load(ctx).filter { it.id != o.id }.map { it.message }
                            val line = SweetLines.pickUnique(o.type, others, exclude = o.message)
                            OccasionStore.upsert(ctx, o.copy(message = line))
                            onChanged()
                        }) { Text("✨ Another sweet line") }
                    }
                }
            }

            if (o.phone.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { Messaging.openWhatsApp(ctx, o.phone, message) },
                        modifier = Modifier.weight(1f),
                    ) { Text("WhatsApp") }
                    OutlinedButton(
                        onClick = { Messaging.openSms(ctx, o.phone, message) },
                        modifier = Modifier.weight(1f),
                    ) { Text("SMS") }
                }
                if (latestPhoto != null) {
                    OutlinedButton(
                        onClick = { Messaging.shareWithPhoto(ctx, o.phone, message, latestPhoto.path) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Send wish with latest photo") }
                }
            }

            Spacer(Modifier.height(20.dp))
            ReminderSummary(o)

            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Memories",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text("+ Add photos") }
            }
            if (o.photos.isEmpty()) {
                Text(
                    "Add photos and collages from each celebration – they'll be kept here, year by year.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                )
            } else {
                o.photos.groupBy { it.year }.entries.sortedByDescending { it.key }.forEach { (year, photos) ->
                    FieldLabel(year.toString(), Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    photos.sortedByDescending { it.addedAt }.chunked(3).forEach { row ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            row.forEach { p ->
                                AsyncImage(
                                    model = File(p.path),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { viewing = p },
                                )
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(40.dp))
        }
    }

    viewing?.let { p ->
        PhotoViewer(
            photo = p,
            onClose = { viewing = null },
            onSend = { Messaging.shareWithPhoto(ctx, o.phone, message, p.path) },
            onSetProfile = {
                OccasionStore.find(ctx, o.id)?.let { OccasionStore.upsert(ctx, it.copy(avatarPath = p.path)) }
                viewing = null
                onChanged()
            },
            onDelete = {
                OccasionStore.find(ctx, o.id)?.let { fresh ->
                    OccasionStore.upsert(
                        ctx,
                        fresh.copy(
                            photos = fresh.photos.filterNot { it.path == p.path },
                            avatarPath = if (fresh.avatarPath == p.path) null else fresh.avatarPath,
                        ),
                    )
                }
                PhotoStore.delete(p.path)
                viewing = null
                onChanged()
            },
        )
    }
}

@Composable
private fun ReminderSummary(o: Occasion) {
    val lines = buildList {
        if (o.remindBefore) add("${Occasion.daysLabel(o.beforeDays)} before at ${Occasion.timeLabel(o.beforeMinutes)}")
        if (o.remindOnDay) add("On the day at ${Occasion.timeLabel(o.dayMinutes)} – celebration pop-up")
        if (o.autoSms) add("Auto SMS on the day")
        if (isEmpty()) add("No reminders – tap ✏️ to set them")
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(
                Icons.Outlined.Notifications,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(12.dp))
            Column {
                lines.forEach {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun PhotoViewer(
    photo: Photo,
    onClose: () -> Unit,
    onSend: () -> Unit,
    onSetProfile: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            AsyncImage(
                model = File(photo.path),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(8.dp),
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .navigationBarsPadding()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TextButton(onClick = onSend) { Text("Send", color = Champagne) }
                TextButton(onClick = onSetProfile) { Text("Set as profile", color = Champagne) }
                TextButton(onClick = { confirmDelete = true }) { Text("Delete", color = Rose) }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this photo?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}
