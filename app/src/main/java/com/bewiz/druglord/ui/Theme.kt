package com.bewiz.druglord.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Neon {
    val bg = Color(0xFF05080F)
    val panel = Color(0xFF101826)
    val panel2 = Color(0xFF0A1119)
    val green = Color(0xFF39FF88)
    val pink = Color(0xFFFF3EA5)
    val cyan = Color(0xFF2EE6FF)
    val amber = Color(0xFFFFC145)
    val red = Color(0xFFFF4D6D)
    val purple = Color(0xFFB46CFF)
    val text = Color(0xFFE6E6F0)
    val dim = Color(0xFF8A8AA3)
}

@Composable
fun DrugLordTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Neon.green,
            onPrimary = Color.Black,
            secondary = Neon.pink,
            tertiary = Neon.cyan,
            background = Neon.bg,
            surface = Neon.panel,
            onSurface = Neon.text,
            onBackground = Neon.text,
            surfaceVariant = Neon.panel2,
            error = Neon.red,
        ),
        content = content,
    )
}
