package sg.maksim.robot.workcell.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf

interface RobotRepository {
    fun observeRobotState(): Flow<RobotState>

    fun observeTaskPresets(): Flow<List<TaskPreset>>

    companion object {
        val EMPTY =
            object : RobotRepository {
                override fun observeRobotState(): Flow<RobotState> = emptyFlow()

                override fun observeTaskPresets(): Flow<List<TaskPreset>> = flowOf(emptyList())
            }
    }
}
