package sg.maksim.robot.workcell.data.source

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import sg.maksim.robot.workcell.domain.model.OperationMode
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RobotModeDataSourceImpl
    @Inject
    constructor() : RobotModeDataSource {
        override val mode: Flow<OperationMode> = flowOf(OperationMode.MANUAL)

        override suspend fun setMode(mode: OperationMode) {
            // Placeholder until real robot-signal mode source is implemented.
        }
    }
