package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.ui.theme.Dimens

private val REGULAR_MAP_HEIGHT = 264.dp

@Suppress("MagicNumber") // Figma artwork and tile dimensions for each layout.
internal enum class AutoMapSize(
    val arm: AutoArtwork,
    val armSize: DpSize,
    val stationSize: DpSize,
    val cubeSize: Dp,
    val padding: Dp,
    val gap: Dp,
) {
    Regular(
        AutoArtwork.Arm,
        DpSize(148.dp, 170.dp),
        DpSize(76.dp, 88.dp),
        20.dp,
        Dimens.paddingMedium,
        Dimens.paddingMedium,
    ),
    Medium(
        AutoArtwork.ArmMedium,
        DpSize(112.48.dp, 129.2.dp),
        DpSize(64.dp, 72.dp),
        18.dp,
        Dimens.paddingMedium,
        Dimens.spacingSmall,
    ),
    Compact(
        AutoArtwork.ArmCompact,
        DpSize(82.88.dp, 95.2.dp),
        DpSize(64.dp, 56.dp),
        14.dp,
        Dimens.spacingSmall,
        Dimens.paddingSmall,
    ),
}

@Composable
internal fun WorkcellMap(
    phase: AutoControlPhase,
    size: AutoMapSize,
) {
    AutoCard(Modifier.fillMaxWidth()) {
        val cardHeight = if (size == AutoMapSize.Regular) REGULAR_MAP_HEIGHT else 0.dp
        Column(
            Modifier.heightIn(min = cardHeight).padding(size.padding),
            verticalArrangement = Arrangement.spacedBy(size.gap),
        ) {
            val mapTitle =
                if (phase.showsLastConfirmedLayout) R.string.auto_last_layout else R.string.auto_workcell_title
            Text(
                text = stringResource(mapTitle),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(size.gap)) {
                    Station(AutoTransfer.First.source, phase.firstTransfer.source, size)
                    Station(AutoTransfer.Second.source, phase.secondTransfer.source, size)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Dimens.paddingTiny),
                ) {
                    size.arm.Draw(Modifier.size(size.armSize))
                    Text(
                        text = stringResource(R.string.auto_robot_arm),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(size.gap)) {
                    Station(AutoTransfer.First.destination, phase.firstTransfer.destination, size)
                    Station(AutoTransfer.Second.destination, phase.secondTransfer.destination, size)
                }
            }
        }
    }
}

@Composable
internal fun AutoCard(
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Dimens.borderThin, MaterialTheme.colorScheme.outline),
        content = content,
    )
}

@Composable
private fun Station(
    number: Int,
    occupancy: StationOccupancy,
    size: AutoMapSize,
) {
    val colors = MaterialTheme.colorScheme
    val accent = occupancy.tone?.contentColor()
    val regular = size == AutoMapSize.Regular
    val radius = if (regular) Dimens.cornerRadiusMedium else Dimens.cornerRadiusSmall
    val numberColor = if (occupancy == StationOccupancy.Empty) colors.onSurfaceVariant else colors.onSurface
    val typography = MaterialTheme.typography
    val label = stringResource(occupancy.label)
    val description = stringResource(R.string.auto_station_description, number, label)
    Surface(
        modifier =
            Modifier
                .width(size.stationSize.width)
                .heightIn(min = size.stationSize.height)
                .clearAndSetSemantics { contentDescription = description },
        shape = RoundedCornerShape(radius),
        color = occupancy.tone?.backgroundColor() ?: colors.surface,
        border = BorderStroke(Dimens.borderThin, accent ?: colors.outline),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Dimens.paddingTiny),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement =
                Arrangement.spacedBy(
                    if (regular) Dimens.paddingTiny else 0.dp,
                    Alignment.CenterVertically,
                ),
        ) {
            Text(
                text = stringResource(R.string.auto_station_number, number),
                style = if (regular) typography.titleLarge else typography.titleSmall,
                color = accent ?: numberColor,
            )
            occupancy.artwork.Draw(Modifier.size(size.cubeSize))
            StationLabel(occupancy, label, accent ?: colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun StationLabel(
    occupancy: StationOccupancy,
    label: String,
    color: Color,
) {
    if (occupancy == StationOccupancy.Occupied) return
    Text(label, style = MaterialTheme.typography.bodySmall, color = color, textAlign = TextAlign.Center)
}
