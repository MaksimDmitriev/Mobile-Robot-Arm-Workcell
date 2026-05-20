package sg.maksim.robot.workcell.ui.view

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotJoint
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.domain.model.TaskPreset
import sg.maksim.robot.workcell.domain.repository.CrashReportRepository
import sg.maksim.robot.workcell.domain.repository.RobotRepository
import sg.maksim.robot.workcell.domain.validation.ConnectionSettingsValidator
import sg.maksim.robot.workcell.util.safeLaunch
import javax.inject.Inject

data class RoboPilotUiState(
    val robot: RobotState? = null,
    val presets: List<TaskPreset> = emptyList(),
    val selectedMode: OperationMode = OperationMode.MANUAL,
    val connection: RobotConnectionSettings = RobotConnectionSettings.DEFAULT,
    val pendingCrashReportsCount: Int = 0,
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

        fun stepJoint(
            joint: RobotJoint,
            deltaDegrees: Int,
        ) {
            safeLaunch {
                repo.stepJoint(joint, deltaDegrees)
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
