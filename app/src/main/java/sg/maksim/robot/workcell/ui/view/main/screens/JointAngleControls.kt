package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.domain.model.JointAngle
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.ui.theme.CARD_BORDER_ALPHA
import sg.maksim.robot.workcell.ui.theme.Dimens
import sg.maksim.robot.workcell.ui.view.RobotControlUiState
import sg.maksim.robot.workcell.ui.view.canExecuteCommand

const val SEND_ALL_JOINT_ANGLES_TAG = "send_all_joint_angles"
private const val JOINT_DEGREES_TAG_PREFIX = "joint_degrees_"
private const val JOINT_STEP_TAG_PREFIX = "joint_step_"
private const val JOINT_DECREASE_SYMBOL = "−"
private const val JOINT_INCREASE_SYMBOL = "+"
private val JOINT_BUTTON_SIZE = 72.dp
private val COMPACT_JOINT_BUTTON_SIZE = 48.dp
private val JOINT_ROW_COMPACT_WIDTH = 400.dp
private val JOINT_DEGREES_FIELD_WIDTH = 88.dp
private val JointDraftsSaver =
    mapSaver(
        save = { it },
        restore = { it.mapValues { (_, value) -> value as String } },
    )

fun jointDegreesTestTag(jointId: String): String = "$JOINT_DEGREES_TAG_PREFIX$jointId"

fun jointStepTestTag(
    jointId: String,
    direction: JointDirection,
): String = "$JOINT_STEP_TAG_PREFIX${jointId}_${direction.name}"

private enum class JointControl(
    val id: String,
    @param:StringRes val title: Int,
) {
    BASE(id = JointAngle.BASE_ID, title = R.string.joint_base),
    SHOULDER(id = JointAngle.SHOULDER_ID, title = R.string.joint_shoulder),
    ELBOW(id = JointAngle.ELBOW_ID, title = R.string.joint_elbow),
    WRIST(id = JointAngle.WRIST_ID, title = R.string.joint_wrist),
    GRIPPER(id = JointAngle.GRIPPER_ID, title = R.string.joint_gripper),
}

@Composable
internal fun JointAngleControls(
    robot: RobotControlUiState,
    onSubmit: (Map<String, Float>) -> Unit,
    onStep: (String, JointDirection) -> Unit = { _, _ -> },
    onHoldStep: ((String, JointDirection, () -> Boolean) -> Unit)? = null,
) {
    val readings = robot.readings
    var drafts by rememberSaveable(stateSaver = JointDraftsSaver) { mutableStateOf(reportedDrafts(readings)) }
    var appliedRevision by rememberSaveable { mutableLongStateOf(readings.readbackRevision) }
    LaunchedEffect(readings.readbackRevision) {
        if (readings.readbackRevision > 0 &&
            readings.readbackRevision != appliedRevision
        ) {
            drafts = reportedDrafts(readings)
            appliedRevision = readings.readbackRevision
        }
    }
    val enabled = robot.robotUiState.canExecuteCommand()
    val allAngles = parsedDrafts(drafts)
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
        JointControl.entries.forEach { joint ->
            JointControlRow(
                joint = joint,
                text = drafts[joint.id].orEmpty(),
                enabled = enabled,
                onEdit = { drafts = drafts + (joint.id to it) },
                onSubmit = { if (enabled) onSubmit(mapOf(joint.id to it)) },
                onStep = { if (enabled) onStep(joint.id, it) },
                onHoldStep = onHoldStep?.let { hold -> { direction, isHeld -> hold(joint.id, direction, isHeld) } },
            )
        }
        Button(
            onClick = { if (enabled && allAngles != null) onSubmit(allAngles) },
            enabled = enabled && allAngles != null,
            modifier = Modifier.fillMaxWidth().testTag(SEND_ALL_JOINT_ANGLES_TAG),
        ) { Text(stringResource(R.string.send_all_joint_angles)) }
    }
}

private fun reportedDrafts(readings: RobotState): Map<String, String> =
    JointAngle.jointIds.associateWith {
        readings.jointAnglesDegrees[it]?.takeIf { angle -> angle.isFinite() }?.toString().orEmpty()
    }

private fun parsedDrafts(drafts: Map<String, String>): Map<String, Float>? =
    JointAngle.jointIds.mapNotNull { joint -> JointAngle.parse(drafts[joint].orEmpty())?.let { joint to it } }
        .toMap().takeIf { it.size == JointAngle.jointIds.size }

@Composable
@Suppress("LongParameterList")
private fun JointControlRow(
    joint: JointControl,
    text: String,
    enabled: Boolean,
    onEdit: (String) -> Unit,
    onSubmit: (Float) -> Unit,
    onStep: (JointDirection) -> Unit,
    onHoldStep: ((JointDirection, () -> Boolean) -> Unit)?,
) {
    val decreaseDescription = stringResource(R.string.joint_decrease_content_description, joint.id)
    val increaseDescription = stringResource(R.string.joint_increase_content_description, joint.id)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
        color = MaterialTheme.colorScheme.surface,
        border =
            BorderStroke(
                Dimens.borderThin,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = CARD_BORDER_ALPHA),
            ),
    ) {
        BoxWithConstraints {
            val buttonSize = if (maxWidth < JOINT_ROW_COMPACT_WIDTH) COMPACT_JOINT_BUTTON_SIZE else JOINT_BUTTON_SIZE
            Row(
                modifier = Modifier.padding(Dimens.paddingMedium),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        joint.id,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        stringResource(joint.title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                JointDegreesField(joint.id, text, enabled, onEdit, onSubmit)
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.paddingMedium)) {
                    JointStepButton(
                        JOINT_DECREASE_SYMBOL,
                        enabled,
                        { onStep(JointDirection.DECREASE) },
                        Modifier.size(buttonSize)
                            .testTag(jointStepTestTag(joint.id, JointDirection.DECREASE))
                            .semantics { contentDescription = decreaseDescription },
                        onHold = onHoldStep?.let { hold -> { isHeld -> hold(JointDirection.DECREASE, isHeld) } },
                    )
                    JointStepButton(
                        JOINT_INCREASE_SYMBOL,
                        enabled,
                        { onStep(JointDirection.INCREASE) },
                        Modifier.size(buttonSize)
                            .testTag(jointStepTestTag(joint.id, JointDirection.INCREASE))
                            .semantics { contentDescription = increaseDescription },
                        onHold = onHoldStep?.let { hold -> { isHeld -> hold(JointDirection.INCREASE, isHeld) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun JointDegreesField(
    jointId: String,
    text: String,
    enabled: Boolean,
    onEdit: (String) -> Unit,
    onSubmit: (Float) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val description = stringResource(R.string.joint_degrees_content_description, jointId)
    val submit = {
        if (enabled) {
            JointAngle.parse(text)?.let {
                onSubmit(it)
                focusManager.clearFocus()
            }
        }
    }
    OutlinedTextField(
        value = text,
        onValueChange = { if (JointAngle.acceptsInput(it)) onEdit(it) },
        enabled = enabled,
        modifier =
            Modifier.width(JOINT_DEGREES_FIELD_WIDTH).testTag(jointDegreesTestTag(jointId))
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
                        if (event.type == KeyEventType.KeyUp) submit()
                        true
                    } else {
                        false
                    }
                }.semantics { contentDescription = description },
        placeholder = { Text(stringResource(R.string.joint_degrees_unavailable)) },
        suffix = { Text(stringResource(R.string.joint_degrees_suffix)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
    )
}

@Composable
private fun JointStepButton(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    onHold: ((() -> Boolean) -> Unit)?,
) {
    var press by remember { mutableStateOf<PointerInputChange?>(null) }
    var heldPress by remember { mutableStateOf<PointerInputChange?>(null) }
    LifecycleResumeEffect(Unit) {
        onPauseOrDispose {
            press = null
            heldPress = null
        }
    }
    val pressModifier =
        if (onHold == null) {
            Modifier
        } else {
            Modifier.trackJointPress { down ->
                press = down
                if (down == null) heldPress = null
            }
        }
    Surface(
        shape = RoundedCornerShape(Dimens.cornerRadiusMedium),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border =
            BorderStroke(
                Dimens.borderThin,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = CARD_BORDER_ALPHA),
            ),
    ) {
        Box(
            modifier =
                modifier.then(pressModifier).combinedClickable(
                    // Keep tracking the active press while its command disables the other controls.
                    enabled = enabled || heldPress != null,
                    role = Role.Button,
                    onClick = { if (enabled) onClick() },
                    onLongClick =
                        onHold?.let { hold ->
                            {
                                val currentPress = press
                                if (enabled && currentPress != null) {
                                    heldPress = currentPress
                                    hold { heldPress === currentPress }
                                }
                            }
                        },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(symbol, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun Modifier.trackJointPress(onPressChanged: (PointerInputChange?) -> Unit): Modifier =
    pointerInput(Unit) {
        awaitEachGesture {
            // Observe the original finger without consuming the clickable's events.
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            onPressChanged(down)
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val pointer = event.changes.firstOrNull { it.id == down.id }
                } while (pointer?.pressed == true && !pointer.isOutOfBounds(size, extendedTouchPadding))
            } finally {
                onPressChanged(null)
            }
        }
    }
