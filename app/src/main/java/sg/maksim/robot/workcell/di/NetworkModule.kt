package sg.maksim.robot.workcell.di

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.data.CrashReportRepositoryImpl
import sg.maksim.robot.workcell.data.RobotJointDataSource
import sg.maksim.robot.workcell.data.RobotJointDataSourceImpl
import sg.maksim.robot.workcell.data.RobotRepositoryImpl
import sg.maksim.robot.workcell.domain.repository.CrashReportRepository
import sg.maksim.robot.workcell.domain.repository.RobotRepository
import javax.inject.Singleton

@Module
interface NetworkModule {
    companion object {
        @Provides
        @Singleton
        fun providesRobotJointDataSource(context: Context): RobotJointDataSource =
            RobotJointDataSourceImpl(context.getString(R.string.robot_readback_failed))
    }

    @Binds
    @Singleton
    fun providesCrashReportRepository(impl: CrashReportRepositoryImpl): CrashReportRepository

    @Binds
    @Singleton
    fun providesRobotRepository(impl: RobotRepositoryImpl): RobotRepository
}
