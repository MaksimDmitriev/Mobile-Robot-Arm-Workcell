// ui/view/RoboPilotViewModel.kt
package com.example.myapplication.ui.view

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.domain.RobotRepository
import com.example.myapplication.domain.RobotState
import com.example.myapplication.domain.TaskPreset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RoboPilotUiState(
    val robot: RobotState? = null,
    val presets: List<TaskPreset> = emptyList(),
)

@HiltViewModel
class RoboPilotViewModel @Inject constructor(
    private val repo: RobotRepository,
) : ViewModel() {

    private val _ui = MutableStateFlow(RoboPilotUiState())
    val ui: StateFlow<RoboPilotUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repo.observeRobotState(),
                repo.observeTaskPresets()
            ) { robot, presets ->
                RoboPilotUiState(robot = robot, presets = presets)
            }.collect { _ui.value = it }
        }
    }

    fun setGripper(open: Boolean) {
        val cur = _ui.value.robot ?: return
        _ui.value = _ui.value.copy(robot = cur.copy(gripperOpen = open))
    }

    companion object {
        val EMPTY = RoboPilotViewModel(repo = RobotRepository.EMPTY)
    }
}
