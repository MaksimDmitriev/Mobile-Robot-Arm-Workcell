package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import sg.maksim.robot.workcell.domain.RobotRepository
import sg.maksim.robot.workcell.domain.RobotState
import sg.maksim.robot.workcell.domain.TaskPreset
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RobotRepositoryImpl
    @Inject
    constructor() : RobotRepository {
        override fun observeRobotState(): Flow<RobotState> = RobotRepository.EMPTY.observeRobotState()

        override fun observeTaskPresets(): Flow<List<TaskPreset>> = RobotRepository.EMPTY.observeTaskPresets()
    }
