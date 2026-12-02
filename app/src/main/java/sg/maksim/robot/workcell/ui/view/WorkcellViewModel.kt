package sg.maksim.robot.workcell.ui.view

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.yield
import sg.maksim.robot.workcell.domain.model.AutoHomePose
import sg.maksim.robot.workcell.domain.model.AutoRun
import sg.maksim.robot.workcell.domain.model.AutoRunStatus
import sg.maksim.robot.workcell.domain.model.DashboardSettings
import sg.maksim.robot.workcell.domain.model.EndEffectorPosition
import sg.maksim.robot.workcell.domain.model.JointDirection
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.repository.AppRepository
import sg.maksim.robot.workcell.domain.repository.RobotControlRepository
import sg.maksim.robot.workcell.domain.validation.ConnectionSettingsValidator
import sg.maksim.robot.workcell.nav.NavRoutes
import sg.maksim.robot.workcell.util.EventContract
import sg.maksim.robot.workcell.util.MobileEventRecorder
import sg.maksim.robot.workcell.util.safeLaunch
import java.io.IOException
import javax.inject.Inject

@Suppress("TooManyFunctions")
class WorkcellViewModel
    @Inject
    constructor(
        private val appRepository: AppRepository,
        private val robotControlRepository: RobotControlRepository,
        private val connectionSettingsValidator: ConnectionSettingsValidator,
        private val mobileEventRecorder: MobileEventRecorder,
    ) : ViewModel() {
        private val _ui = MutableStateFlow(WorkcellUiState())
        val ui: StateFlow<WorkcellUiState> = _ui.asStateFlow()

        private val operations = RobotOperations(viewModelScope, robotControlRepository::checkConnection)
        val messages: StateFlow<List<RobotMessage>> = operations.messages

        private val _autoRun = MutableStateFlow<AutoRun?>(null)
        val autoRun: StateFlow<AutoRun?> = _autoRun.asStateFlow()
        private var stopRequestInFlight = false

        internal fun setForeground(foreground: Boolean) {
            operations.setForeground(foreground)
        }

        fun onScreenStarted(route: NavRoutes) {
            mobileEventRecorder.record(EventContract.EVENT_SCREEN_START, mapOf("screen" to route.screenName))
        }

        fun onScreenStopped(route: NavRoutes) {
            mobileEventRecorder.record(EventContract.EVENT_SCREEN_STOP, mapOf("screen" to route.screenName))
        }

        fun onNavigationPressed(route: NavRoutes) {
            val event =
                when (route) {
                    NavRoutes.MANUAL_CONTROL -> EventContract.EVENT_MANUAL_PRESSED
                    NavRoutes.AUTO_CONTROL -> EventContract.EVENT_AUTO_PRESSED
                    NavRoutes.SETTINGS -> EventContract.EVENT_SETTINGS_PRESSED
                }
            mobileEventRecorder.record(event, emptyMap())
        }

        fun onConnectPressed() {
            mobileEventRecorder.record(EventContract.EVENT_CONNECT_PRESSED, emptyMap())
        }

        fun dismissMessage(id: Long) {
            operations.dismissMessage(id)
        }

        fun setEndEffectorPosition(position: EndEffectorPosition) {
            operations.run(RobotUiState.ExecutingManualCommand) {
                _autoRun.value = null
                robotControlRepository.setEndEffectorPosition(position)
            }
        }

        fun stepJoint(
            jointId: String,
            direction: JointDirection,
        ) = runJointSteps(jointId, direction)

        internal fun holdJointStep(
            jointId: String,
            direction: JointDirection,
            isHeld: () -> Boolean,
        ) = runJointSteps(jointId, direction, isHeld)

        private fun runJointSteps(
            jointId: String,
            direction: JointDirection,
            isHeld: (() -> Boolean)? = null,
        ) {
            operations.run(RobotUiState.ExecutingManualCommand) {
                if (isHeld?.invoke() == false) return@run
                _autoRun.value = null
                do {
                    robotControlRepository.stepJoint(jointId, direction)
                    if (isHeld != null) yield()
                } while (isHeld?.invoke() == true)
            }
        }

        fun setJointAngles(angles: Map<String, Float>) {
            operations.run(RobotUiState.ExecutingManualCommand) {
                _autoRun.value = null
                robotControlRepository.setJointAngles(angles)
            }
        }

        init {
            safeLaunch {
                combine(
                    robotControlRepository.observeRobotState(),
                    appRepository.observeMode(),
                    appRepository.observeConnectionSettings(),
                    appRepository.observeDashboardSettings(),
                    operations.state,
                ) { robot, mode, connection, dashboard, robotUiState ->
                    WorkcellUiState(
                        app =
                            AppUiState(
                                selectedMode = mode,
                                connectionSettings = connection,
                                dashboardSettings = dashboard,
                            ),
                        robot = RobotControlUiState(readings = robot, robotUiState = robotUiState),
                    )
                }.collect { _ui.value = it }
            }
            operations.run(RobotUiState.Connecting) {
                robotControlRepository.connect()
            }
        }

        fun setMode(mode: OperationMode) {
            if (operations.state.value == RobotUiState.ExecutingAutoCommand) return
            safeLaunch {
                appRepository.setMode(mode)
            }
        }

        fun startAuto() {
            operations.run(RobotUiState.ExecutingAutoCommand) {
                _autoRun.value = null
                robotControlRepository.runAuto { _autoRun.value = it }
            }
        }

        fun stopAuto() {
            val run = _autoRun.value
            if (run?.status != AutoRunStatus.Running || stopRequestInFlight) return
            val runId = run.runId ?: return
            stopRequestInFlight = true
            safeLaunch {
                try {
                    robotControlRepository.stopAuto(runId)
                } catch (exception: IOException) {
                    operations.reportError(exception)
                } finally {
                    stopRequestInFlight = false
                }
            }
        }

        fun resetAuto() {
            if (_autoRun.value?.status != AutoRunStatus.Stopped) return
            operations.run(RobotUiState.ExecutingAutoCommand) {
                robotControlRepository.setJointAngles(AutoHomePose.jointAnglesDegrees)
                _autoRun.value = null
            }
        }

        fun setConnectionSettings(settings: RobotConnectionSettings) {
            operations.run(RobotUiState.Connecting) {
                _autoRun.value = null
                appRepository.setConnectionSettings(settings)
                robotControlRepository.connect()
            }
        }

        fun saveDashboardSettings(settings: DashboardSettings) {
            safeLaunch {
                appRepository.setDashboardSettings(settings)
            }
        }

        fun isValidIpAddress(ipAddress: String): Boolean = connectionSettingsValidator.isValidIpv4(ipAddress)

        fun parsePort(portText: String): Int? = connectionSettingsValidator.parsePort(portText)
    }
