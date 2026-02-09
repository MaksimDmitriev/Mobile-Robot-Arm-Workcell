package sg.maksim.robot.workcell.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme =
    darkColorScheme(
        primary = Cyan500,
        onPrimary = Slate950,
        primaryContainer = Cyan700,
        onPrimaryContainer = Slate50,
        secondary = Slate400,
        onSecondary = Slate950,
        background = Slate950,
        onBackground = Slate50,
        surface = Slate900,
        onSurface = Slate50,
        surfaceVariant = Slate800,
        onSurfaceVariant = Slate400,
        outline = Slate600,
        outlineVariant = Slate700,
        error = Red500,
        onError = Slate50,
    )

private val LightColorScheme =
    lightColorScheme(
        primary = Cyan500,
        onPrimary = Slate950,
        primaryContainer = Cyan50,
        onPrimaryContainer = Cyan700,
        secondary = Cyan700,
        onSecondary = Slate50,
        secondaryContainer = Cyan50,
        onSecondaryContainer = Cyan700,
        background = Slate50,
        onBackground = Slate950,
        surface = Slate0,
        onSurface = Slate950,
        surfaceVariant = Slate100,
        onSurfaceVariant = Slate600,
        outline = Slate200Light,
        outlineVariant = Slate300,
        error = Red500,
        onError = Slate50,
    )

@Composable
fun RoboPilotTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    content: @Composable () -> Unit,
) {
    val colorScheme =
        if (darkTheme) {
            DarkColorScheme
        } else {
            LightColorScheme
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
