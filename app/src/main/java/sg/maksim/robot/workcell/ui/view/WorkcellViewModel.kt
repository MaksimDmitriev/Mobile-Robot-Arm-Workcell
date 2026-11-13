package sg.maksim.robot.workcell.ui.view

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.repository.AppRepository
import sg.maksim.robot.workcell.domain.repository.CrashReportRepository
import sg.maksim.robot.workcell.domain.repository.RobotControlRepository
import sg.maksim.robot.workcell.domain.validation.ConnectionSettingsValidator
import sg.maksim.robot.workcell.util.safeLaunch
import javax.inject.Inject

class WorkcellViewModel
    @Inject
    constructor(
        private val appRepository: AppRepository,
        private val robotControlRepository: RobotControlRepository,
        private val crashReportRepository: CrashReportRepository,
        private val connectionSettingsValidator: ConnectionSettingsValidator,
    ) : ViewModel() {
        private val _ui = MutableStateFlow(WorkcellUiState())
        val ui: StateFlow<WorkcellUiState> = _ui.asStateFlow()

        private val operations = RobotOperations(viewModelScope)
        val messages: StateFlow<List<RobotMessage>> = operations.messages

        fun dismissMessage(id: Long) {
            operations.dismissMessage(id)
        }

        fun setEndEffectorPosition(position: EndEffectorPosition) {
            operations.run(RobotUiState.ExecutingManualCommand) {
                robotControlRepository.setEndEffectorPosition(position)
            }
        }

        fun stepJoint(
            jointId: String,
            direction: JointDirection,
        ) {
            operations.run(RobotUiState.ExecutingManualCommand) { robotControlRepository.stepJoint(jointId, direction) }
        }

        fun setJointAngles(angles: Map<String, Float>) {
            operations.run(RobotUiState.ExecutingManualCommand) { robotControlRepository.setJointAngles(angles) }
        }

        init {
            safeLaunch {
                combine(
                    robotControlRepository.observeRobotState(),
                    appRepository.observeMode(),
                    appRepository.observeConnectionSettings(),
                    crashReportRepository.observePendingCrashReports(),
                    operations.state,
                ) { robot, mode, connection, pendingCrashReports, robotUiState ->
                    WorkcellUiState(
                        app =
                            AppUiState(
                                selectedMode = mode,
                                connectionSettings = connection,
                                pendingCrashReportsCount = pendingCrashReports.size,
                            ),
                        robot = RobotControlUiState(readings = robot, robotUiState = robotUiState),
                    )
                }.collect { _ui.value = it }
            }
        }

        fun setMode(mode: OperationMode) {
            if (operations.state.value == RobotUiState.ExecutingAutoCommand) return
            safeLaunch {
                appRepository.setMode(mode)
            }
        }

        fun emergencyStop() {
            safeLaunch {
                robotControlRepository.emergencyStop()
            }
        }

        fun setConnectionSettings(settings: RobotConnectionSettings) {
            operations.run(RobotUiState.Connecting) {
                appRepository.setConnectionSettings(settings)
                robotControlRepository.connect()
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
