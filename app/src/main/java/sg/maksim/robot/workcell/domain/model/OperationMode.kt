package sg.maksim.robot.workcell.domain.model

import androidx.annotation.StringRes
import sg.maksim.robot.workcell.R

enum class OperationMode(
    @StringRes val label: Int,
    @StringRes val description: Int,
) {
    MANUAL(
        label = R.string.operation_mode_manual_label,
        description = R.string.operation_mode_manual_description,
    ),
    AUTO(
        label = R.string.operation_mode_auto_label,
        description = R.string.operation_mode_auto_description,
    ),
}
