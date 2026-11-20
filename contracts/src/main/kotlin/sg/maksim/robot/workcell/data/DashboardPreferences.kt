package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.Flow
import sg.maksim.robot.workcell.domain.model.DashboardSettings

interface DashboardPreferences {
    val dashboard: Flow<DashboardSettings>

    suspend fun setDashboard(settings: DashboardSettings)
}
