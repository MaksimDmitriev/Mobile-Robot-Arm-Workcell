package sg.maksim.robot.workcell.util

import android.app.Application
import sg.maksim.robot.workcell.data.CrashReportStore
import sg.maksim.robot.workcell.data.CrashReportStoreImpl
import sg.maksim.robot.workcell.di.AppComponent
import sg.maksim.robot.workcell.di.DaggerAppComponent
import java.io.File

const val TAG = "Workcell"

class MyApp : Application() {
    lateinit var appComponent: AppComponent

    override fun onCreate() {
        super.onCreate()
        // One store for the whole app. CrashReporter gets it before Dagger exists,
        // so crashes during Dagger setup are saved too.
        val crashReportStore = CrashReportStoreImpl(File(filesDir, CrashReportStore.DIRECTORY_NAME).path)
        CrashReporter.install(this, crashReportStore)
        appComponent = DaggerAppComponent.factory().create(this, crashReportStore)
    }
}
