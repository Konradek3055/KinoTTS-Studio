package pl.kinotts.studio.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.kinotts.studio.R

/** Colours taken from the launcher icon (ic_kinotts_launcher.xml) and styles.xml. */
object KinoColors {
    val Background = Color(0xFF111318)
    val Surface = Color(0xFF161C28)
    val SurfaceHigh = Color(0xFF1B2232)
    val Panel = Color(0xFF1D3557)
    val Navy = Color(0xFF101827)
    val Teal = Color(0xFF56D6C2)
    val Violet = Color(0xFF7C5CFC)
    val Text = Color(0xFFF4F7FB)
    val Muted = Color(0xFF8A94A6)
    val Record = Color(0xFFFF5A6E)
    val Warning = Color(0xFFF2B84B)
    val Outline = Color(0xFF2A3142)
}

val KinoColorScheme = darkColorScheme(
    primary = KinoColors.Teal,
    onPrimary = KinoColors.Navy,
    primaryContainer = KinoColors.Panel,
    onPrimaryContainer = KinoColors.Text,
    secondary = KinoColors.Violet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2B2363),
    onSecondaryContainer = KinoColors.Text,
    tertiary = KinoColors.Violet,
    background = KinoColors.Background,
    onBackground = KinoColors.Text,
    surface = KinoColors.Background,
    onSurface = KinoColors.Text,
    surfaceVariant = KinoColors.SurfaceHigh,
    onSurfaceVariant = KinoColors.Muted,
    surfaceContainerLowest = KinoColors.Background,
    surfaceContainerLow = KinoColors.Surface,
    surfaceContainer = KinoColors.Surface,
    surfaceContainerHigh = KinoColors.SurfaceHigh,
    surfaceContainerHighest = KinoColors.SurfaceHigh,
    outline = KinoColors.Outline,
    outlineVariant = Color(0xFF232A38),
    error = KinoColors.Record
)

@Composable
fun KinoHeader(subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.drawable.ic_kinotts_launcher),
            contentDescription = null,
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(11.dp))
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text("KinoTTS Studio", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = KinoColors.Text)
            Text(subtitle, fontSize = 12.sp, color = KinoColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun KinoCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = KinoColors.Surface,
        border = BorderStroke(1.dp, KinoColors.Outline)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
fun SectionLabel(text: String, color: Color = KinoColors.Teal, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 2.sp)
}

/** Rounded bars; [played] (0..1) colours the part already played. Empty list → flat idle line. */
@Composable
fun WaveformBars(
    levels: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = KinoColors.Teal,
    slots: Int = levels.size.coerceAtLeast(1),
    played: Float? = null,
    dimColor: Color = KinoColors.Muted.copy(alpha = 0.45f)
) {
    Canvas(modifier) {
        val n = slots.coerceAtLeast(1)
        val slot = size.width / n
        val barW = slot * 0.58f
        val mid = size.height / 2f
        for (i in 0 until n) {
            val level = levels.getOrNull(i - (n - levels.size).coerceAtLeast(0)) ?: 0f
            val h = (level.coerceIn(0f, 1f) * size.height).coerceAtLeast(barW.coerceAtMost(6f))
            val c = if (played != null && (i + 0.5f) / n > played) dimColor else if (levels.isEmpty()) dimColor else color
            drawRoundRect(
                color = c,
                topLeft = Offset(i * slot + (slot - barW) / 2f, mid - h / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
fun RecordButton(recording: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "rec")
    val pulse by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )
    Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
        if (recording) {
            Canvas(Modifier.size(150.dp)) {
                val base = size.minDimension / 2f * 0.55f
                for (k in 0 until 2) {
                    val p = (pulse + k * 0.5f) % 1f
                    drawCircle(KinoColors.Record.copy(alpha = 0.35f * (1f - p)), radius = base + (size.minDimension / 2f - base) * p)
                }
            }
        }
        Box(
            Modifier.size(84.dp).clip(CircleShape)
                .background(if (enabled) KinoColors.Record else KinoColors.Record.copy(alpha = 0.35f))
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (recording) Icons.Default.Stop else Icons.Default.Mic,
                contentDescription = null, tint = Color.White, modifier = Modifier.size(38.dp)
            )
        }
    }
}

@Composable
fun ScoreRing(score: Int, label: String, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(score / 100f, animationSpec = tween(1200), label = "score")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = size.minDimension * 0.11f
            val arcSize = Size(size.minDimension - stroke, size.minDimension - stroke)
            val topLeft = Offset((size.width - arcSize.width) / 2f, (size.height - arcSize.height) / 2f)
            drawArc(KinoColors.Panel, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            rotate(-90f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(KinoColors.Teal, KinoColors.Violet, KinoColors.Teal)),
                    startAngle = 0f, sweepAngle = 360f * animated, useCenter = false,
                    topLeft = topLeft, size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${(animated * 100).toInt()}", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = KinoColors.Text)
            Text(label, fontSize = 12.sp, color = KinoColors.Muted)
        }
    }
}

@Composable
fun MetricRow(label: String, value: Float, detail: String, good: Boolean) {
    val animated by animateFloatAsState(value.coerceIn(0f, 1f), animationSpec = tween(900), label = "metric")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = KinoColors.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text(detail, color = KinoColors.Muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.width(8.dp))
            Icon(
                if (good) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = if (good) KinoColors.Teal else KinoColors.Warning,
                modifier = Modifier.size(20.dp)
            )
        }
        LinearProgressIndicator(
            progress = { animated },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = if (good) KinoColors.Teal else KinoColors.Warning,
            trackColor = KinoColors.Panel,
            drawStopIndicator = {}
        )
    }
}

@Composable
fun GradientButton(text: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val brush = Brush.horizontalGradient(listOf(KinoColors.Violet, KinoColors.Teal))
    Box(
        modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(29.dp))
            .background(brush)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp,
            modifier = Modifier.alpha(if (enabled) 1f else 0.6f))
    }
}

@Composable
fun EnginePills(options: List<String>, selected: String, enabled: Boolean, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        options.forEach { name ->
            val on = name == selected
            Box(
                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp))
                    .background(if (on) KinoColors.Violet else Color.Transparent)
                    .then(if (on) Modifier else Modifier.background(KinoColors.Surface))
                    .clickable(enabled = enabled && !on) { onSelect(name) },
                contentAlignment = Alignment.Center
            ) {
                Text(name, color = if (on) Color.White else KinoColors.Muted, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun VoiceAvatar(name: String, size: Int = 36) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(KinoColors.Teal),
        contentAlignment = Alignment.Center
    ) {
        Text(name.trim().take(1).uppercase().ifEmpty { "?" }, color = KinoColors.Navy, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun PlayerCard(
    title: String,
    fileName: String,
    levels: List<Float>,
    playing: Boolean,
    played: Float,
    onToggle: () -> Unit,
    trailing: @Composable () -> Unit
) {
    KinoCard {
        SectionLabel(title)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(KinoColors.Teal).clickable(onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null,
                    tint = KinoColors.Navy, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(14.dp))
            WaveformBars(levels, Modifier.weight(1f).height(56.dp), played = played)
        }
        Text(fileName, color = KinoColors.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start)
        trailing()
    }
}

fun formatClock(seconds: Int): String = "%02d:%02d".format(seconds / 60, seconds % 60)

/** 01 · 02 · 03 step bar shown above the Studio pager. */
@Composable
fun StepTabs(current: Int, labels: List<String>, done: List<Boolean>, enabled: Boolean, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        labels.forEachIndexed { i, label ->
            val active = i == current
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = enabled) { onSelect(i) }
                    .padding(vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "%02d".format(i + 1),
                        color = if (active || done.getOrElse(i) { false }) KinoColors.Teal else KinoColors.Muted,
                        fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        label, color = if (active) KinoColors.Text else KinoColors.Muted,
                        fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(
                        when {
                            active -> KinoColors.Teal
                            done.getOrElse(i) { false } -> KinoColors.Teal.copy(alpha = 0.4f)
                            else -> KinoColors.Outline
                        }
                    )
                )
            }
        }
    }
}

/** Selected voice: avatar, name and details; tapping opens the voice list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceRow(name: String, detail: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = KinoColors.SurfaceHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            VoiceAvatar(name, 40)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, color = KinoColors.Text, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail, color = KinoColors.Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Default.ExpandMore, contentDescription = null, tint = KinoColors.Muted)
        }
    }
}
