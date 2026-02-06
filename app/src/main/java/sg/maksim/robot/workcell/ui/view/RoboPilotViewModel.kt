package sg.maksim.robot.workcell.ui.view

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import sg.maksim.robot.workcell.domain.OperationMode
import sg.maksim.robot.workcell.domain.RobotRepository
import sg.maksim.robot.workcell.domain.RobotState
import sg.maksim.robot.workcell.domain.TaskPreset
import javax.inject.Inject

data class RoboPilotUiState(
    val robot: RobotState? = null,
    val presets: List<TaskPreset> = emptyList(),
    val selectedMode: OperationMode = OperationMode.MANUAL,
)

class RoboPilotViewModel
    @Inject
    constructor(
        private val repo: RobotRepository,
    ) : ViewModel() {
        private val _ui = MutableStateFlow(RoboPilotUiState())
        val ui: StateFlow<RoboPilotUiState> = _ui.asStateFlow()

        init {
            viewModelScope.launch {
                combine(
                    repo.observeRobotState(),
                    repo.observeTaskPresets(),
                    repo.observeMode(),
                ) { robot, presets, mode ->
                    RoboPilotUiState(robot = robot, presets = presets, selectedMode = mode)
                }.collect { _ui.value = it }
            }
        }

        fun setMode(mode: OperationMode) {
            viewModelScope.launch {
                repo.setMode(mode)
            }
        }

        fun emergencyStop() {
            viewModelScope.launch {
                repo.emergencyStop()
            }
        }
    }
