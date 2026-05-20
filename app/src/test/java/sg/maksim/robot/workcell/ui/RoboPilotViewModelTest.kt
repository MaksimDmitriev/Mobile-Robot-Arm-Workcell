package sg.maksim.robot.workcell.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.CrashReport
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.model.RobotJoint
import sg.maksim.robot.workcell.domain.model.RobotState
import sg.maksim.robot.workcell.domain.model.TaskPreset
import sg.maksim.robot.workcell.domain.repository.CrashReportRepository
import sg.maksim.robot.workcell.domain.repository.RobotRepository
import sg.maksim.robot.workcell.domain.validation.ConnectionSettingsValidator
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel

private const val TEST_STEP_DEGREES = 10

@OptIn(ExperimentalCoroutinesApi::class)
class RoboPilotViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `stepJoint delegates to repository`() =
        runTest {
            val robotRepository = FakeRobotRepository()
            val viewModel =
                RoboPilotViewModel(
                    repo = robotRepository,
                    crashReportRepository = FakeCrashReportRepository(),
                    connectionSettingsValidator = FakeConnectionSettingsValidator(),
                )

            viewModel.stepJoint(RobotJoint.BASE, TEST_STEP_DEGREES)
            advanceUntilIdle()

            assertEquals(
                StepJointRequest(joint = RobotJoint.BASE, deltaDegrees = TEST_STEP_DEGREES),
                robotRepository.lastStepJointRequest,
            )
        }

    private class FakeRobotRepository : RobotRepository {
        private val robotState = MutableStateFlow(RobotState.EMPTY)
        private val presets = MutableStateFlow<List<TaskPreset>>(emptyList())
        private val mode = MutableStateFlow(OperationMode.MANUAL)
        private val connection = MutableStateFlow(RobotConnectionSettings.DEFAULT)

        var lastStepJointRequest: StepJointRequest? = null

        override fun observeRobotState(): Flow<RobotState> = robotState

        override fun observeTaskPresets(): Flow<List<TaskPreset>> = presets

        override fun observeMode(): Flow<OperationMode> = mode

        override fun observeConnectionSettings(): Flow<RobotConnectionSettings> = connection

        override suspend fun setMode(mode: OperationMode) {
            this.mode.value = mode
        }

        override suspend fun setConnectionSettings(settings: RobotConnectionSettings) {
            connection.value = settings
        }

        override suspend fun stepJoint(
            joint: RobotJoint,
            deltaDegrees: Int,
        ): String {
            lastStepJointRequest = StepJointRequest(joint = joint, deltaDegrees = deltaDegrees)
            return "Sent"
        }

        override suspend fun emergencyStop() {
            mode.value = OperationMode.MANUAL
        }
    }

    private class FakeCrashReportRepository : CrashReportRepository {
        override fun observePendingCrashReports(): Flow<List<CrashReport>> = MutableStateFlow(emptyList())

        override suspend fun reportPendingCrashReports() = Unit
    }

    private class FakeConnectionSettingsValidator : ConnectionSettingsValidator {
        override fun isValidIpv4(ip: String): Boolean = true

        override fun parsePort(portText: String): Int? = portText.toIntOrNull()
    }

    private data class StepJointRequest(
        val joint: RobotJoint,
        val deltaDegrees: Int,
    )
}
