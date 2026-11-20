package com.wishreminder.app.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wishreminder.app.data.Occasion
import com.wishreminder.app.data.OccasionType
import com.wishreminder.app.reminder.Messaging
import java.time.LocalDate

private val CelebrationBackground = Brush.verticalGradient(
    listOf(Color(0xFF1E1611), Color(0xFF0D0D11), Color(0xFF22181A))
)
private val Cream = Color(0xFFF5EEE2)

/** Full-screen "it's their day" pop-up. Always dark & gold, regardless of the system theme. */
@Composable
fun CelebrationScreen(o: Occasion, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val today = LocalDate.now()
    val message = o.formattedMessage(today)
    val years = o.yearsOn(today)
    val latestPhoto = o.photos.maxByOrNull { it.addedAt }

    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.6f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow),
        label = "pop",
    )

    val tagline = when (o.type) {
        OccasionType.BIRTHDAY ->
            if (years != null) "turns $years today ✨" else "it's their special day ✨"
        OccasionType.ANNIVERSARY ->
            if (years != null) "$years beautiful years together 💞" else "celebrating love today 💞"
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(CelebrationBackground),
    ) {
        Confetti(Modifier.fillMaxSize(), count = 80)
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(24.dp))
            Avatar(
                o, 150.dp,
                Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            )
            Spacer(Modifier.height(28.dp))
            Text(o.type.emoji, fontSize = 40.sp)
            Text(
                o.type.greeting,
                style = MaterialTheme.typography.displaySmall,
                color = Champagne,
                textAlign = TextAlign.Center,
            )
            Text(
                o.name,
                style = MaterialTheme.typography.headlineMedium,
                color = Cream,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                tagline,
                style = MaterialTheme.typography.titleMedium,
                fontStyle = FontStyle.Italic,
                color = Rose,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.06f),
                border = BorderStroke(0.5.dp, Champagne.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "“$message”",
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Cream,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(20.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
            if (o.phone.isNotBlank()) {
                Button(
                    onClick = { Messaging.openWhatsApp(ctx, o.phone, message) },
                    colors = ButtonDefaults.buttonColors(containerColor = Champagne, contentColor = Ink),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) { Text("Send wishes on WhatsApp") }
                Spacer(Modifier.height(10.dp))
                if (latestPhoto != null) {
                    OutlinedButton(
                        onClick = { Messaging.shareWithPhoto(ctx, o.phone, message, latestPhoto.path) },
                        border = BorderStroke(1.dp, Champagne.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Send with a memory 📸", color = Champagne) }
                    Spacer(Modifier.height(10.dp))
                }
                OutlinedButton(
                    onClick = { Messaging.openSms(ctx, o.phone, message) },
                    border = BorderStroke(1.dp, Champagne.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Send SMS", color = Champagne) }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onClose) { Text("Close", color = Cream.copy(alpha = 0.7f)) }
        }
    }
}
