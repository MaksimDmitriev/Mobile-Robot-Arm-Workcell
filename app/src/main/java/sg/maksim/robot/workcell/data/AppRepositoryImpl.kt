package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import sg.maksim.robot.workcell.domain.model.DashboardSettings
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import sg.maksim.robot.workcell.domain.repository.AppRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppRepositoryImpl
    @Inject
    constructor(
        private val robotModeDataSource: RobotModeDataSource,
        private val connectionPreferences: ConnectionPreferences,
        private val dashboardPreferences: DashboardPreferences,
    ) : AppRepository {
        override fun observeMode(): Flow<OperationMode> = robotModeDataSource.mode

        override fun observeConnectionSettings(): Flow<RobotConnectionSettings> = connectionPreferences.connection

        override fun observeDashboardSettings(): Flow<DashboardSettings> = dashboardPreferences.dashboard

        override suspend fun setMode(mode: OperationMode) {
            robotModeDataSource.setMode(mode)
        }

        override suspend fun setConnectionSettings(settings: RobotConnectionSettings) {
            connectionPreferences.setConnection(settings)
        }

        override suspend fun setDashboardSettings(settings: DashboardSettings) {
            dashboardPreferences.setDashboard(settings)
        }
    }
