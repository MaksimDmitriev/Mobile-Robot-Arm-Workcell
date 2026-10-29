package sg.maksim.robot.workcell.ui.view

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.repository.CrashReportRepository
import sg.maksim.robot.workcell.domain.repository.RobotRepository
import sg.maksim.robot.workcell.domain.validation.ConnectionSettingsValidator
import sg.maksim.robot.workcell.util.safeLaunch
import java.io.IOException
import javax.inject.Inject

class WorkcellViewModel
    @Inject
    constructor(
        private val repo: RobotRepository,
        private val crashReportRepository: CrashReportRepository,
        private val connectionSettingsValidator: ConnectionSettingsValidator,
    ) : ViewModel() {
        private val _ui = MutableStateFlow(WorkcellUiState())
        val ui: StateFlow<WorkcellUiState> = _ui.asStateFlow()

        private val robotUiStateFlow = MutableStateFlow<RobotUiState>(RobotUiState.Disconnected)

        fun setEndEffectorPosition(position: EndEffectorPosition) {
            runRobotOperation(RobotUiState.ExecutingCommand) { repo.setEndEffectorPosition(position) }
        }

        fun setJointAngle(
            jointId: String,
            degrees: Float,
        ) {
            runRobotOperation(RobotUiState.ExecutingCommand) { repo.setJointAngle(jointId, degrees) }
        }

        private fun runRobotOperation(
            robotUiState: RobotUiState.Active,
            operation: suspend () -> Unit,
        ) {
            val currentRobotUiState = robotUiStateFlow.value
            if (currentRobotUiState is RobotUiState.Active) return
            if (!robotUiStateFlow.compareAndSet(currentRobotUiState, robotUiState)) return
            safeLaunch {
                var resultingRobotUiState: RobotUiState = RobotUiState.Disconnected
                try {
                    operation()
                    resultingRobotUiState = RobotUiState.Connected
                } catch (exception: IOException) {
                    resultingRobotUiState = RobotUiState.Error(exception.message ?: "Robot request failed")
                } finally {
                    robotUiStateFlow.value = resultingRobotUiState
                }
            }
        }

        init {
            safeLaunch {
                combine(
                    repo.observeRobotState(),
                    repo.observeMode(),
                    repo.observeConnectionSettings(),
                    crashReportRepository.observePendingCrashReports(),
                    robotUiStateFlow,
                ) { robot, mode, connection, pendingCrashReports, robotUiState ->
                    WorkcellUiState(
                        app =
                            AppUiState(
                                selectedMode = mode,
                                connectionSettings = connection,
                                pendingCrashReportsCount = pendingCrashReports.size,
                            ),
                        robot =
                            RobotControlUiState(
                                jointAnglesDegrees = robot.jointAnglesDegrees,
                                robotUiState = robotUiState,
                            ),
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
            runRobotOperation(RobotUiState.Connecting) {
                repo.setConnectionSettings(settings)
                repo.connect()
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
