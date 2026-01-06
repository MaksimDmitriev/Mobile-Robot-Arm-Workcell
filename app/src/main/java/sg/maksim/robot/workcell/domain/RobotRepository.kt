// domain/RobotRepository.kt
package sg.maksim.robot.workcell.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface RobotRepository {
    fun observeRobotState(): Flow<RobotState>

    fun observeTaskPresets(): Flow<List<TaskPreset>>

    companion object {
        val EMPTY =
            object : RobotRepository {
                override fun observeRobotState(): Flow<RobotState> =
                    flowOf(
                        RobotState(
                            connected = false,
                            mode = RobotMode.IDLE,
                            joints = listOf(0f, 0f, 0f, 0f, 0f),
                            position = RobotPosition(0f, 0f, 0f),
                            gripperOpen = true,
                            errors = emptyList(),
                        ),
                    )

                override fun observeTaskPresets(): Flow<List<TaskPreset>> = flowOf(emptyList())
            }
    }
}
