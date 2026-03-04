package ch.tickets.reminder.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// KeiBuess brand colors - Swiss-inspired but playful
val SbbRed = Color(0xFFEB0000)
val SbbRedDark = Color(0xFFB80000)
val CoralPink = Color(0xFFFF6B6B)
val SoftBlue = Color(0xFF4ECDC4)
val DarkNavy = Color(0xFF1A1A2E)
val DeepPurple = Color(0xFF16213E)
val AccentGold = Color(0xFFFFD93D)
val SuccessGreen = Color(0xFF6BCB77)
val SoftWhite = Color(0xFFF8F9FA)

private val DarkColorScheme = darkColorScheme(
    primary = CoralPink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF93000A),
    secondary = SoftBlue,
    onSecondary = Color.Black,
    tertiary = AccentGold,
    background = DarkNavy,
    surface = DeepPurple,
    surfaceVariant = Color(0xFF2A2A4A),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFB8B8D0),
    outline = Color(0xFF4A4A6A),
)

private val LightColorScheme = lightColorScheme(
    primary = SbbRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD5),
    secondary = SoftBlue,
    onSecondary = Color.Black,
    tertiary = AccentGold,
    background = SoftWhite,
    surface = Color.White,
    surfaceVariant = Color(0xFFF0F0F5),
    onBackground = DarkNavy,
    onSurface = DarkNavy,
    onSurfaceVariant = Color(0xFF6B6B8A),
    outline = Color(0xFFD0D0E0),
)

@Composable
fun KeiBuessTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Use our custom colors
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
