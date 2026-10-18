package sg.maksim.robot.workcell.ui.view

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.domain.model.TaskPreset
import sg.maksim.robot.workcell.domain.repository.CrashReportRepository
import sg.maksim.robot.workcell.domain.repository.RobotRepository
import sg.maksim.robot.workcell.domain.validation.ConnectionSettingsValidator
import sg.maksim.robot.workcell.util.safeLaunch
import java.io.IOException
import javax.inject.Inject

data class RoboPilotUiState(
    val robot: RobotState? = null,
    val presets: List<TaskPreset> = emptyList(),
    val selectedMode: OperationMode = OperationMode.MANUAL,
    val connection: RobotConnectionSettings = RobotConnectionSettings.DEFAULT,
    val pendingCrashReportsCount: Int = 0,
)

data class JointCommandUiState(
    val isSending: Boolean = false,
    val error: String? = null,
)

class RoboPilotViewModel
    @Inject
    constructor(
        private val repo: RobotRepository,
        private val crashReportRepository: CrashReportRepository,
        private val connectionSettingsValidator: ConnectionSettingsValidator,
    ) : ViewModel() {
        private val _ui = MutableStateFlow(RoboPilotUiState())
        val ui: StateFlow<RoboPilotUiState> = _ui.asStateFlow()

        private val _jointCommand = MutableStateFlow(JointCommandUiState())
        val jointCommand: StateFlow<JointCommandUiState> = _jointCommand.asStateFlow()

        fun setJointAngle(
            jointId: String,
            degrees: Float,
        ) {
            if (_jointCommand.value.isSending) return
            _jointCommand.value = JointCommandUiState(isSending = true)
            safeLaunch {
                try {
                    repo.setJointAngle(jointId, degrees)
                    _jointCommand.value = JointCommandUiState()
                } catch (exception: IOException) {
                    _jointCommand.value = JointCommandUiState(error = exception.message ?: "Robot request failed")
                } finally {
                    _jointCommand.value = _jointCommand.value.copy(isSending = false)
                }
            }
        }

        init {
            safeLaunch {
                combine(
                    repo.observeRobotState(),
                    repo.observeTaskPresets(),
                    repo.observeMode(),
                    repo.observeConnectionSettings(),
                    crashReportRepository.observePendingCrashReports(),
                ) { robot, presets, mode, connection, pendingCrashReports ->
                    RoboPilotUiState(
                        robot = robot,
                        presets = presets,
                        selectedMode = mode,
                        connection = connection,
                        pendingCrashReportsCount = pendingCrashReports.size,
                    )
                }.collect { _ui.value = it }
            }
        }

        fun setMode(mode: OperationMode) {
            safeLaunch {
                repo.setMode(mode)
            }
        }

        fun emergencyStop() {
            safeLaunch {
                repo.emergencyStop()
            }
        }

        fun setConnectionSettings(settings: RobotConnectionSettings) {
            safeLaunch {
                repo.setConnectionSettings(settings)
            }
        }

        fun reportPendingCrashReports() {
            safeLaunch {
                crashReportRepository.reportPendingCrashReports()
            }
        }

        fun isValidIpAddress(ipAddress: String): Boolean = connectionSettingsValidator.isValidIpv4(ipAddress)

        fun parsePort(portText: String): Int? = connectionSettingsValidator.parsePort(portText)
    }
