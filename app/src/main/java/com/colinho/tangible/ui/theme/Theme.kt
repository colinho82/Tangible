package com.colinho.tangible.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF10221B)
val Paper = Color(0xFFF3EFE6)
val Jade = Color(0xFF2F6F5E)
val JadeDeep = Color(0xFF1D473C)
val Gold = Color(0xFFB6883E)
val Clay = Color(0xFFB1543B)
val Slate = Color(0xFF6F7A74)
val Line = Color(0xFFDCD6C8)
val Card = Color(0xFFFBF9F3)

private val scheme = lightColorScheme(
    primary = Jade,
    onPrimary = Paper,
    primaryContainer = JadeDeep,
    onPrimaryContainer = Paper,
    secondary = Gold,
    background = Paper,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = Card,
    onSurfaceVariant = Slate,
    error = Clay,
    outline = Line
)

@Composable
fun TangibleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
