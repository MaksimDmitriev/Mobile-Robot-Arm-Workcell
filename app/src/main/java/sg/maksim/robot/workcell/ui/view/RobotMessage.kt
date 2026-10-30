package sg.maksim.robot.workcell.ui.view

import androidx.annotation.StringRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.data.RobotReadbackFailure

/** A transient operational error, retained until its snackbar is dismissed. */
data class RobotMessage(
    val id: Long,
    val message: String,
    @param:StringRes val messageResId: Int? = null,
)

internal class RobotMessages {
    private val pending = MutableStateFlow<List<RobotMessage>>(emptyList())
    val messages: StateFlow<List<RobotMessage>> = pending.asStateFlow()
    private var nextId = 0L

    fun add(exception: Exception) {
        val message =
            RobotMessage(
                id = ++nextId,
                message = exception.message ?: "Robot request failed",
                messageResId = if (exception is RobotReadbackFailure) R.string.robot_readback_failed else null,
            )
        pending.update { it + message }
    }

    fun dismiss(id: Long) {
        pending.update { messages -> messages.filterNot { it.id == id } }
    }
}
