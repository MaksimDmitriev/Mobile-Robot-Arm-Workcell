package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.ui.theme.Dimens

private val COMPACT_ROW_HEIGHT = 28.dp
private val REGULAR_ROW_HEIGHT = 40.dp
private val COMPACT_ICON_BACKGROUND = 22.dp
private val REGULAR_ICON_BACKGROUND = 28.dp
private val COMPACT_ICON_SIZE = 14.dp
private val REGULAR_ICON_SIZE = 18.dp
private val COMPACT_PROGRESS_HEIGHT = 104.dp
private val REGULAR_PROGRESS_HEIGHT = 148.dp

@Composable
internal fun TransferProgress(
    phase: AutoControlPhase,
    compact: Boolean,
) {
    val padding = if (compact) Dimens.spacingSmall else Dimens.paddingMedium
    val gap = if (compact) Dimens.paddingTiny else Dimens.paddingSmall
    val minHeight = if (compact) COMPACT_PROGRESS_HEIGHT else REGULAR_PROGRESS_HEIGHT
    AutoCard(Modifier.fillMaxWidth()) {
        Column(Modifier.heightIn(min = minHeight).padding(padding), verticalArrangement = Arrangement.spacedBy(gap)) {
            Text(
                text = stringResource(R.string.auto_transfer_progress),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TransferRow(AutoTransfer.First, phase.firstTransfer, compact)
            TransferRow(AutoTransfer.Second, phase.secondTransfer, compact)
        }
    }
}

@Composable
private fun TransferRow(
    transfer: AutoTransfer,
    status: TransferStatus,
    compact: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val accent = status.tone?.contentColor() ?: colors.onSurfaceVariant
    val tint = status.tone?.backgroundColor() ?: colors.surfaceVariant
    val container = if (status == TransferStatus.Picking) tint else colors.surface
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = if (compact) COMPACT_ROW_HEIGHT else REGULAR_ROW_HEIGHT)
                .background(container, RoundedCornerShape(Dimens.cornerRadiusSmall))
                .padding(horizontal = if (compact) 0.dp else Dimens.paddingSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) Dimens.paddingSmall else Dimens.spacingSmall),
    ) {
        Box(
            Modifier
                .size(if (compact) COMPACT_ICON_BACKGROUND else REGULAR_ICON_BACKGROUND)
                .background(tint, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            status.artwork.Draw(Modifier.size(if (compact) COMPACT_ICON_SIZE else REGULAR_ICON_SIZE))
        }
        Text(
            text = stringResource(R.string.auto_transfer_route, transfer.source, transfer.destination),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            color = if (status == TransferStatus.Picking) accent else colors.onSurface,
        )
        status.label?.let {
            Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = accent)
        }
    }
}
