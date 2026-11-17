package sg.maksim.robot.workcell.ui.view.main.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.ui.theme.LinkConnected
import sg.maksim.robot.workcell.ui.theme.LinkConnectedOnLight
import sg.maksim.robot.workcell.ui.theme.LinkConnecting
import sg.maksim.robot.workcell.ui.theme.LinkConnectingOnLight
import sg.maksim.robot.workcell.ui.theme.LinkDisconnected
import sg.maksim.robot.workcell.ui.theme.LinkDisconnectedOnLight
import sg.maksim.robot.workcell.ui.view.LinkStatus
import sg.maksim.robot.workcell.ui.view.RobotUiState
import sg.maksim.robot.workcell.ui.view.linkStatus

// Preserve the existing status hook for UI tests and accessibility clients.
const val ROBOT_STATUS_FIELD_TAG = "robot_status_field"
private const val LINK_BACKGROUND_ALPHA = 0.12f
private const val LINK_BORDER_ALPHA = 0.35f
private const val HALO_DURATION_MILLIS = 1500
private const val HALO_MAX_SCALE = 2.6f
private const val HALO_INITIAL_ALPHA = 0.55f
private val LINK_DOT_SIZE = 8.dp
private val LINK_LABEL_SPACING = 8.dp
private val LINK_HORIZONTAL_PADDING = 10.dp
private val LINK_VERTICAL_PADDING = 6.dp
internal val LinkStatusTextStyle =
    TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp,
    )
internal val LinkStatusLabelInsets = LINK_DOT_SIZE + LINK_LABEL_SPACING + LINK_HORIZONTAL_PADDING * 2
private const val ROBOT_LINK_LABEL = "robot link"

@Composable
internal fun linkStatusLabel(status: LinkStatus): String =
    stringResource(
        when (status) {
            LinkStatus.Disconnected -> R.string.robot_status_not_connected
            LinkStatus.Connecting -> R.string.robot_status_connecting
            LinkStatus.Connected -> R.string.robot_status_connected
        },
    )

@Composable
internal fun LinkStatusPill(
    robotUiState: RobotUiState,
    modifier: Modifier = Modifier,
) {
    val link = robotUiState.linkStatus
    val busy = robotUiState is RobotUiState.Active
    val inProgress = busy && link == LinkStatus.Connected
    val label = if (inProgress) stringResource(R.string.robot_status_in_progress) else linkStatusLabel(link)
    val description =
        stringResource(
            if (inProgress) R.string.robot_status_content_description else R.string.robot_link_content_description,
            label,
        )
    val status = if (busy) LinkStatus.Connecting else link
    val tint =
        when (status) {
            LinkStatus.Disconnected -> LinkDisconnected
            LinkStatus.Connecting -> LinkConnecting
            LinkStatus.Connected -> LinkConnected
        }
    // As in Figma, use deeper label colors on light surfaces for legible status text.
    val labelColor =
        if (MaterialTheme.colorScheme.background.luminance() > MaterialTheme.colorScheme.onBackground.luminance()) {
            when (status) {
                LinkStatus.Disconnected -> LinkDisconnectedOnLight
                LinkStatus.Connecting -> LinkConnectingOnLight
                LinkStatus.Connected -> LinkConnectedOnLight
            }
        } else {
            tint
        }
    Row(
        modifier =
            modifier
                .testTag(ROBOT_STATUS_FIELD_TAG)
                .clearAndSetSemantics {
                    contentDescription = description
                    liveRegion = LiveRegionMode.Polite
                }
                // Draw the rounded background and border without clipping the expanding halo.
                .background(tint.copy(alpha = LINK_BACKGROUND_ALPHA), CircleShape)
                .border(1.dp, tint.copy(alpha = LINK_BORDER_ALPHA), CircleShape)
                .padding(horizontal = LINK_HORIZONTAL_PADDING, vertical = LINK_VERTICAL_PADDING),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LINK_LABEL_SPACING),
    ) {
        if (busy) {
            AnimatedStatusDot(tint)
        } else {
            Canvas(Modifier.size(LINK_DOT_SIZE)) { drawCircle(tint) }
        }
        Text(text = label, color = labelColor, style = LinkStatusTextStyle, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun AnimatedStatusDot(tint: Color) {
    val transition = rememberInfiniteTransition(label = ROBOT_LINK_LABEL)
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = HALO_MAX_SCALE,
        animationSpec = infiniteRepeatable(tween(HALO_DURATION_MILLIS), RepeatMode.Restart),
        label = "halo scale",
    )
    val alpha by transition.animateFloat(
        initialValue = HALO_INITIAL_ALPHA,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(HALO_DURATION_MILLIS), RepeatMode.Restart),
        label = "halo opacity",
    )
    Canvas(Modifier.size(LINK_DOT_SIZE)) {
        drawCircle(tint.copy(alpha = alpha), radius = size.minDimension / 2 * scale)
        drawCircle(tint)
    }
}
