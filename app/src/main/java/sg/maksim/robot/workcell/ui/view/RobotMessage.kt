package sg.maksim.robot.workcell.ui.view

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** A transient operational error, retained until its snackbar is dismissed. */
data class RobotMessage(val id: Long, val message: String)

internal class RobotMessages {
    private val pending = MutableStateFlow<List<RobotMessage>>(emptyList())
    val messages: StateFlow<List<RobotMessage>> = pending.asStateFlow()
    private var nextId = 0L

    fun add(exception: Exception) {
        val message = RobotMessage(++nextId, exception.message ?: "Robot request failed")
        pending.update { it + message }
    }

    fun dismiss(id: Long) {
        pending.update { messages -> messages.filterNot { it.id == id } }
    }
}
