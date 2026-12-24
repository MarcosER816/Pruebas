package com.pruebas.posetracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val Cyan = Color(0xFF4DD0E1)
private val Amber = Color(0xFFFFB74D)
private val Mist = Color(0xFFE8EEF2)
private val Ink = Color(0xFF101417)

/** Always dark: a bright interface around a live picture makes the picture hard to see. */
private val Colors = darkColorScheme(
    primary = Cyan,
    onPrimary = Color(0xFF00363D),
    secondaryContainer = Color(0xFF1F4D54),
    onSecondaryContainer = Color(0xFFC3F3FA),
    background = Ink,
    onBackground = Mist,
    surface = Ink,
    onSurface = Mist,
    onSurfaceVariant = Color(0xFFBCC7CD),
    surfaceContainer = Color(0xFF1B2125),
    surfaceContainerHigh = Color(0xFF252C31),
    outline = Color(0xFF6F7B82),
    outlineVariant = Color(0xFF3B454B),
)

/** The person's left and right sides differ in colour, so crossed limbs stay readable. */
object SkeletonColors {
    val left = Cyan
    val right = Amber
    val center = Mist
    val outline = Color(0xB3000000)
}

object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 16.dp
    val l = 24.dp
}

@Composable
fun PoseTrackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
