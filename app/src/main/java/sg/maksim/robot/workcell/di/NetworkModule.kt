package sg.maksim.robot.workcell.di

import dagger.Binds
import dagger.Module
import sg.maksim.robot.workcell.data.CrashReportRepositoryImpl
import sg.maksim.robot.workcell.data.RobotJointDataSource
import sg.maksim.robot.workcell.data.RobotJointDataSourceImpl
import sg.maksim.robot.workcell.data.RobotRepositoryImpl
import sg.maksim.robot.workcell.domain.repository.CrashReportRepository
import sg.maksim.robot.workcell.domain.repository.RobotRepository
import javax.inject.Singleton

@Module
interface NetworkModule {
    @Binds
    fun providesRobotJointDataSource(impl: RobotJointDataSourceImpl): RobotJointDataSource

    @Binds
    @Singleton
    fun providesCrashReportRepository(impl: CrashReportRepositoryImpl): CrashReportRepository

    @Binds
    @Singleton
    fun providesRobotRepository(impl: RobotRepositoryImpl): RobotRepository
}
