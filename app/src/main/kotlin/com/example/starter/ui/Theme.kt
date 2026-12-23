package com.example.starter.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.colorResource
import com.example.starter.R

@Composable
fun AppTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val brand = colorResource(R.color.brand)
    MaterialTheme(colorScheme = remember(brand, dark) { brandColors(brand, dark) }, content = content)
}

/** Makes light and dark colours from the one in app.properties, and keeps every text readable. */
fun brandColors(brand: Color, dark: Boolean): ColorScheme {
    val background = if (dark) Color(0xFF111318) else Color(0xFFFAFAFC)
    val text = if (dark) Color(0xFFE6E7EB) else Color(0xFF1A1C20)
    val softText = if (dark) Color(0xFFB4B8C0) else Color(0xFF565B66)
    val card = if (dark) Color(0xFF1D2026) else Color(0xFFFFFFFF)
    val field = if (dark) Color(0xFF262A31) else Color(0xFFECEEF2)
    val primary = readable(brand, card)
    val tint = lerp(card, primary, if (dark) 0.22f else 0.12f)

    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = if (contrast(Color.White, primary) >= 4.5f) Color.White else Color(0xFF1A1C20),
        primaryContainer = tint,
        onPrimaryContainer = readable(primary, tint),
        secondaryContainer = tint,
        onSecondaryContainer = readable(primary, tint),
        background = background,
        onBackground = text,
        surface = background,
        onSurface = text,
        onSurfaceVariant = softText,
        surfaceContainerLowest = card,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = field,
        surfaceContainerHighest = field,
        surfaceTint = primary,
    )
}

/** Makes a colour darker or lighter, but only as much as text in it needs. */
private fun readable(color: Color, on: Color): Color {
    val towards = if (on.luminance() > 0.18f) Color.Black else Color.White
    return (0..20).map { lerp(color, towards, it / 20f) }.first { contrast(it, on) >= 4.5f }
}

/** How well two colours stand apart, from 1 (the same) to 21 (black on white). Text needs 4.5. */
internal fun contrast(a: Color, b: Color): Float {
    val (low, high) = listOf(a.luminance(), b.luminance()).sorted()
    return (high + 0.05f) / (low + 0.05f)
}
