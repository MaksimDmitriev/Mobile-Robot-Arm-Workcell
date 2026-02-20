package sg.maksim.robot.workcell.util

import android.app.Application
import sg.maksim.robot.workcell.di.AppComponent
import sg.maksim.robot.workcell.di.DaggerAppComponent

const val TAG = "RoboPilot"

class MyApp : Application() {
    lateinit var appComponent: AppComponent

    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
        GlobalCoroutineErrorHandler.install(this)
        appComponent = DaggerAppComponent.factory().create(this)
    }
}
