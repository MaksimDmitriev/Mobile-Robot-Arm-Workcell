package sg.maksim.robot.workcell.ui.view.main.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private const val MIN_ROTATION_ANGLE = -180f
private const val MAX_ROTATION_ANGLE = 180f

@Composable
fun JointBar(
    jointName: String,
    degrees: Float,
    range: ClosedFloatingPointRange<Float> = MIN_ROTATION_ANGLE..MAX_ROTATION_ANGLE,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(jointName, style = MaterialTheme.typography.bodyMedium)
            Text("${"%.1f".format(degrees)}°", style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = {
                ((degrees - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
