package sg.maksim.robot.workcell.di

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.data.AppRepositoryImpl
import sg.maksim.robot.workcell.data.CrashReportStore
import sg.maksim.robot.workcell.data.CrashReportUploader
import sg.maksim.robot.workcell.data.CrashReportUploaderImpl
import sg.maksim.robot.workcell.data.DashboardPreferences
import sg.maksim.robot.workcell.data.MobileEventUploader
import sg.maksim.robot.workcell.data.RobotControlRepositoryImpl
import sg.maksim.robot.workcell.data.RobotJointDataSource
import sg.maksim.robot.workcell.data.RobotJointDataSourceImpl
import sg.maksim.robot.workcell.data.RobotPairingStore
import sg.maksim.robot.workcell.domain.repository.AppRepository
import sg.maksim.robot.workcell.domain.repository.RobotControlRepository
import sg.maksim.robot.workcell.util.MobileEventRecorder
import sg.maksim.robot.workcell.util.MobileInstrumentation
import sg.maksim.robot.workcell.util.RobotHttpInstrumentation
import javax.inject.Singleton

@Module
interface NetworkModule {
    companion object {
        @Provides
        @Singleton
        fun providesRobotJointDataSource(
            context: Context,
            recorder: MobileEventRecorder,
            pairingStore: RobotPairingStore,
        ): RobotJointDataSource =
            RobotJointDataSourceImpl(
                readbackFailedMessage = context.getString(R.string.robot_readback_failed),
                httpEvents = RobotHttpInstrumentation(recorder),
                pairingToken = pairingStore::token,
            )

        @Provides
        @Singleton
        fun providesCrashReportUploader(
            store: CrashReportStore,
            dashboardPreferences: DashboardPreferences,
        ): CrashReportUploader = CrashReportUploaderImpl(store) { dashboardPreferences.dashboard.first().baseUrl }

        @Provides
        @Singleton
        fun providesMobileEventRecorder(
            applicationScope: CoroutineScope,
            dashboardPreferences: DashboardPreferences,
        ): MobileEventRecorder {
            val uploader = MobileEventUploader { dashboardPreferences.dashboard.first().baseUrl }
            return MobileInstrumentation(applicationScope, uploader::upload)
        }
    }

    @Binds
    @Singleton
    fun providesAppRepository(impl: AppRepositoryImpl): AppRepository

    @Binds
    @Singleton
    fun providesRobotControlRepository(impl: RobotControlRepositoryImpl): RobotControlRepository
}
