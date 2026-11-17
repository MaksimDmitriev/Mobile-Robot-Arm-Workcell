package sg.maksim.robot.workcell.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

internal enum class AutoTone(
    private val lightContent: Color,
    private val darkContent: Color,
    private val lightBackground: Color,
    private val darkBackground: Color,
) {
    Success(LinkConnectedOnLight, LinkConnectedOnDark, LinkConnectedSurfaceLight, LinkConnectedSurfaceDark),
    Picking(Color(0xFF164E63), Color(0xFF22D3EE), Color(0xFFECFEFF), Color(0xFF123039)),
    Warning(Color(0xFF92400E), Color(0xFFFBBF24), Color(0xFFFFF5E0), Color(0xFF342A1B)),
    Error(Color(0xFF991B1B), Color(0xFFFCA5A5), Color(0xFFFEE2E2), Color(0xFF450A0A)),
    ;

    @Composable
    fun contentColor(): Color = if (isAutoDarkTheme()) darkContent else lightContent

    @Composable
    fun backgroundColor(): Color = if (isAutoDarkTheme()) darkBackground else lightBackground
}

@Composable
internal fun autoAccentColor(): Color = if (isAutoDarkTheme()) MaterialTheme.colorScheme.primary else Cyan700

@Composable
internal fun isAutoDarkTheme(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < MaterialTheme.colorScheme.onBackground.luminance()
