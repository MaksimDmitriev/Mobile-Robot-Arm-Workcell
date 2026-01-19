package sg.maksim.robot.workcell.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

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
        error = Red500,
        onError = Slate50,
    )

private val LightColorScheme =
    lightColorScheme(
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
        error = Red500,
        onError = Slate50,
    )

@Composable
fun RoboPilotTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
