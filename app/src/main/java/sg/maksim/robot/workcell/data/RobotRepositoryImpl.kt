// data/RobotRepositoryImpl.kt
package sg.maksim.robot.workcell.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import sg.maksim.robot.workcell.domain.RobotMode
import sg.maksim.robot.workcell.domain.RobotPosition
import sg.maksim.robot.workcell.domain.RobotRepository
import sg.maksim.robot.workcell.domain.RobotState
import sg.maksim.robot.workcell.domain.TaskPreset
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RobotRepositoryImpl
    @Inject
    constructor() : RobotRepository {
        override fun observeRobotState(): Flow<RobotState> =
            flow {
                // Initial (matches your React mock vibe)
                var state =
                    RobotState(
                        connected = true,
                        mode = RobotMode.MANUAL,
                        joints = listOf(45.2f, -23.5f, 67.8f, 12.3f, -5.7f),
                        position = RobotPosition(x = 150.5f, y = -42.3f, z = 180.0f),
                        gripperOpen = false,
                        errors = emptyList(),
                    )
                emit(state)

                // Small dummy updates
                while (true) {
                    delay(1500)
                    state =
                        state.copy(
                            joints = state.joints.mapIndexed { i, v -> v + (if (i % 2 == 0) 0.3f else -0.2f) },
                            position = state.position.copy(x = state.position.x + 0.5f),
                        )
                    emit(state)
                }
            }

        override fun observeTaskPresets(): Flow<List<TaskPreset>> =
            flowOf(
                listOf(
                    TaskPreset(
                        id = "1",
                        name = "Pick & Place (Demo)",
                        pick = RobotPosition(120f, 10f, 60f),
                        place = RobotPosition(180f, -40f, 80f),
                    ),
                    TaskPreset(
                        id = "2",
                        name = "Stack Blocks (Demo)",
                        pick = RobotPosition(140f, 30f, 50f),
                        place = RobotPosition(200f, 10f, 90f),
                    ),
                ),
            )
    }
