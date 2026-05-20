package sg.maksim.robot.workcell.di

import dagger.Binds
import dagger.Module
import sg.maksim.robot.workcell.data.ConnectionPreferences
import sg.maksim.robot.workcell.data.ConnectionPreferencesImpl
import sg.maksim.robot.workcell.data.CrashReportDataSource
import sg.maksim.robot.workcell.data.CrashReportDataSourceImpl
import sg.maksim.robot.workcell.data.RobotCommandDataSource
import sg.maksim.robot.workcell.data.RobotCommandDataSourceImpl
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
    fun bindCrashReportDataSource(impl: CrashReportDataSourceImpl): CrashReportDataSource

    @Binds
    @Singleton
    fun bindRobotCommandDataSource(impl: RobotCommandDataSourceImpl): RobotCommandDataSource
}
