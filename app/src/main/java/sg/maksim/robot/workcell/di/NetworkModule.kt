package sg.maksim.robot.workcell.di

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import sg.maksim.robot.workcell.BuildConfig
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.data.AppRepositoryImpl
import sg.maksim.robot.workcell.data.CrashReportRepositoryImpl
import sg.maksim.robot.workcell.data.CrashReportStore
import sg.maksim.robot.workcell.data.CrashReportUploader
import sg.maksim.robot.workcell.data.CrashReportUploaderImpl
import sg.maksim.robot.workcell.data.RobotControlRepositoryImpl
import sg.maksim.robot.workcell.data.RobotJointDataSource
import sg.maksim.robot.workcell.data.RobotJointDataSourceImpl
import sg.maksim.robot.workcell.domain.repository.AppRepository
import sg.maksim.robot.workcell.domain.repository.CrashReportRepository
import sg.maksim.robot.workcell.domain.repository.RobotControlRepository
import javax.inject.Singleton

@Module
interface NetworkModule {
    companion object {
        @Provides
        @Singleton
        fun providesRobotJointDataSource(context: Context): RobotJointDataSource =
            RobotJointDataSourceImpl(context.getString(R.string.robot_readback_failed))

        @Provides
        @Singleton
        fun providesCrashReportUploader(store: CrashReportStore): CrashReportUploader =
            CrashReportUploaderImpl(store, BuildConfig.CRASH_REPORT_SERVER_URL)
    }

    @Binds
    @Singleton
    fun providesCrashReportRepository(impl: CrashReportRepositoryImpl): CrashReportRepository

    @Binds
    @Singleton
    fun providesAppRepository(impl: AppRepositoryImpl): AppRepository

    @Binds
    @Singleton
    fun providesRobotControlRepository(impl: RobotControlRepositoryImpl): RobotControlRepository
}
