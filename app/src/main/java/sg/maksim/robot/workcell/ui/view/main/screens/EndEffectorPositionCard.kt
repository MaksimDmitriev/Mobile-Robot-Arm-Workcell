package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.ui.theme.CARD_BORDER_ALPHA
import sg.maksim.robot.workcell.ui.theme.Dimens

const val END_EFFECTOR_POSITION_CARD_TAG = "end_effector_position_card"
const val SEND_END_EFFECTOR_POSITION_TAG = "send_end_effector_position"
const val END_EFFECTOR_X_TAG = "end_effector_X"
const val END_EFFECTOR_Y_TAG = "end_effector_Y"
const val END_EFFECTOR_Z_TAG = "end_effector_Z"

private const val X_AXIS = "X"
private const val Y_AXIS = "Y"
private const val Z_AXIS = "Z"

@Composable
internal fun EndEffectorPositionCard(
    enabled: Boolean,
    onSubmit: (EndEffectorPosition) -> Unit,
    reportedPosition: EndEffectorPosition = EndEffectorPosition.EMPTY,
    readbackRevision: Long = 0,
) {
    var x by rememberSaveable { mutableStateOf(reportedPosition.x.toString()) }
    var y by rememberSaveable { mutableStateOf(reportedPosition.y.toString()) }
    var z by rememberSaveable { mutableStateOf(reportedPosition.z.toString()) }
    var appliedRevision by rememberSaveable { mutableLongStateOf(readbackRevision) }
    LaunchedEffect(readbackRevision) {
        if (readbackRevision > 0 && readbackRevision != appliedRevision) {
            x = reportedPosition.x.toString()
            y = reportedPosition.y.toString()
            z = reportedPosition.z.toString()
            appliedRevision = readbackRevision
        }
    }
    val position = EndEffectorPosition.parse(x, y, z)
    val focusManager = LocalFocusManager.current
    Surface(
        modifier = Modifier.fillMaxWidth().testTag(END_EFFECTOR_POSITION_CARD_TAG),
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
        color = MaterialTheme.colorScheme.surface,
        border =
            BorderStroke(
                width = Dimens.borderThin,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = CARD_BORDER_ALPHA),
            ),
    ) {
        Column(
            modifier = Modifier.padding(Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
        ) {
            EndEffectorHeading()
            CoordinateField(X_AXIS, END_EFFECTOR_X_TAG, x, { x = it }, enabled)
            CoordinateField(Y_AXIS, END_EFFECTOR_Y_TAG, y, { y = it }, enabled)
            CoordinateField(Z_AXIS, END_EFFECTOR_Z_TAG, z, { z = it }, enabled)
            Button(
                onClick = {
                    if (enabled && position != null) {
                        onSubmit(position)
                        focusManager.clearFocus()
                    }
                },
                enabled = enabled && position != null,
                modifier = Modifier.fillMaxWidth().testTag(SEND_END_EFFECTOR_POSITION_TAG),
            ) {
                Text(stringResource(R.string.end_effector_send))
            }
        }
    }
}

@Composable
private fun EndEffectorHeading() {
    Text(
        text = stringResource(R.string.end_effector_title),
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

@Composable
private fun CoordinateField(
    axis: String,
    tag: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().testTag(tag),
        label = { Text(stringResource(R.string.end_effector_axis_label, axis)) },
        enabled = enabled,
        singleLine = true,
        isError = value.isNotEmpty() && value.toFloatOrNull()?.isFinite() != true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
    )
}
