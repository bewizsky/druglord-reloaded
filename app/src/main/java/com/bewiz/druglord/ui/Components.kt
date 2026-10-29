package com.bewiz.druglord.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bewiz.druglord.game.Good
import kotlin.math.abs

fun money(v: Long): String = (if (v < 0) "-$" else "$") + "%,d".format(abs(v))

fun compact(v: Long): String {
    val a = abs(v).toDouble()
    val sign = if (v < 0) "-" else ""
    return sign + when {
        a >= 1e9 -> "$%.1fB".format(a / 1e9)
        a >= 1e6 -> "$%.2fM".format(a / 1e6)
        a >= 1e4 -> "$%.1fK".format(a / 1e3)
        else -> "$%,d".format(abs(v))
    }
}

fun glow(color: Color, size: TextUnit = 14.sp, weight: FontWeight = FontWeight.Bold, blur: Float = 18f) = TextStyle(
    color = color,
    fontSize = size,
    fontWeight = weight,
    shadow = Shadow(color = color.copy(alpha = 0.8f), blurRadius = blur),
)

val Mono = FontFamily.Monospace

@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    glowColor: Color = Neon.cyan,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF16233A), Color(0xFF0A1220))))
            .border(1.dp, Brush.linearGradient(listOf(glowColor.copy(alpha = 0.6f), glowColor.copy(alpha = 0.1f))), shape)
            .padding(14.dp),
        content = content,
    )
}

@Composable
fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Neon.green,
    enabled: Boolean = true,
    filled: Boolean = false,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.35f)
            .clip(shape)
            .background(if (filled) color else color.copy(alpha = 0.10f))
            .border(1.5.dp, color, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text.uppercase(),
            style = if (filled) TextStyle(color = Color.Black, fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 1.sp)
            else glow(color, 13.sp, blur = 10f).copy(letterSpacing = 1.sp),
        )
    }
}

@Composable
fun AnimatedMoney(value: Long, style: TextStyle, modifier: Modifier = Modifier, compactMode: Boolean = false) {
    val anim = remember { Animatable(value.toFloat()) }
    LaunchedEffect(value) { anim.animateTo(value.toFloat(), tween(700)) }
    val shown = if (anim.isRunning) anim.value.toLong() else value
    Text(if (compactMode) compact(shown) else money(shown), style = style, modifier = modifier, maxLines = 1)
}

@Composable
fun StatBar(label: String, fraction: Float, color: Color, valueText: String, modifier: Modifier = Modifier) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(700), label = "bar")
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Neon.dim, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(valueText, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = Mono)
        }
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF22223A)),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(f)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.6f), color))),
            )
        }
    }
}

@Composable
fun GoodBadge(good: Good, modifier: Modifier = Modifier) {
    val c = Color(good.color)
    Box(
        modifier
            .width(52.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(c.copy(alpha = 0.14f))
            .border(1.dp, c.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(good.tag, style = glow(c, 11.sp, FontWeight.Black, 8f), fontFamily = Mono)
    }
}

@Composable
fun Chip(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(text, color = color, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
    }
}

@Composable
fun SectionTitle(text: String, color: Color = Neon.cyan, modifier: Modifier = Modifier) {
    Text(text.uppercase(), style = glow(color, 13.sp, FontWeight.Black, 12f).copy(letterSpacing = 2.sp), modifier = modifier)
}

@Composable
fun AmountDialog(
    title: String,
    max: Long,
    color: Color,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var frac by remember { mutableFloatStateOf(1f) }
    val amount = (max * frac).toLong()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neon.panel,
        title = { Text(title, style = glow(color, 18.sp)) },
        text = {
            Column {
                Text(money(amount), style = glow(Neon.text, 28.sp, FontWeight.Black, 6f), fontFamily = Mono)
                Spacer(Modifier.height(8.dp))
                Slider(
                    value = frac,
                    onValueChange = { frac = it },
                    colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.25f, 0.5f, 1f).forEach { p ->
                        NeonButton(if (p == 1f) "Max" else "${(p * 100).toInt()}%", { frac = p }, color = color)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(amount); onDismiss() }, enabled = amount > 0) {
                Text("CONFIRM", color = color, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL", color = Neon.dim) } },
    )
}

@Composable
fun Modifier.padH(): Modifier = this.padding(horizontal = 14.dp)
