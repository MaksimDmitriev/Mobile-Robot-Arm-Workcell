package sg.maksim.robot.workcell.ui.view.main.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val EMERGENCY_STOP_FAB_SIZE = 88.dp
private val EMERGENCY_STOP_FAB_ELEVATION = 10.dp

@Composable
fun EmergencyStopFab(
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FloatingActionButton(
        onClick = onClick,
        modifier =
            modifier
                .size(EMERGENCY_STOP_FAB_SIZE)
                .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.error,
        contentColor = MaterialTheme.colorScheme.onError,
        elevation =
            FloatingActionButtonDefaults.elevation(
                defaultElevation = EMERGENCY_STOP_FAB_ELEVATION,
                pressedElevation = EMERGENCY_STOP_FAB_ELEVATION,
                focusedElevation = EMERGENCY_STOP_FAB_ELEVATION,
                hoveredElevation = EMERGENCY_STOP_FAB_ELEVATION,
            ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onError,
        )
    }
}

