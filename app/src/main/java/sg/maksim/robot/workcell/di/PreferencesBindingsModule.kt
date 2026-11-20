package sg.maksim.robot.workcell.di

import dagger.Binds
import dagger.Module
import sg.maksim.robot.workcell.data.ConnectionPreferences
import sg.maksim.robot.workcell.data.ConnectionPreferencesImpl
import sg.maksim.robot.workcell.data.DashboardPreferences
import sg.maksim.robot.workcell.data.DashboardPreferencesImpl
import sg.maksim.robot.workcell.data.RobotModeDataSource
import sg.maksim.robot.workcell.data.RobotModeDataSourceImpl
import javax.inject.Singleton

@Module
interface PreferencesBindingsModule {
    @Binds
    @Singleton
    fun bindRobotModeDataSource(impl: RobotModeDataSourceImpl): RobotModeDataSource

    @Binds
    @Singleton
    fun bindConnectionPreferences(impl: ConnectionPreferencesImpl): ConnectionPreferences

    @Binds
    @Singleton
    fun bindDashboardPreferences(impl: DashboardPreferencesImpl): DashboardPreferences
}
