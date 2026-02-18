package sg.maksim.robot.workcell.di

import dagger.Binds
import dagger.Module
import sg.maksim.robot.workcell.data.preferences.ConnectionPreferences
import sg.maksim.robot.workcell.data.preferences.ConnectionPreferencesImpl
import sg.maksim.robot.workcell.data.source.CrashReportDataSource
import sg.maksim.robot.workcell.data.source.CrashReportDataSourceImpl
import sg.maksim.robot.workcell.data.source.RobotModeDataSource
import sg.maksim.robot.workcell.data.source.RobotModeDataSourceImpl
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
    fun bindCrashReportDataSource(impl: CrashReportDataSourceImpl): CrashReportDataSource
}
