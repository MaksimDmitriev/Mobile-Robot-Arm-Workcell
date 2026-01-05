// MyApp.kt
package sg.maksim.robot.workcell

import android.app.Application
import sg.maksim.robot.workcell.di.AppComponent
import sg.maksim.robot.workcell.di.DaggerAppComponent

const val TAG = "RoboPilot"

class MyApp : Application() {
    lateinit var appComponent: AppComponent

    override fun onCreate() {
        super.onCreate()
        appComponent = DaggerAppComponent.factory().create(this)
    }
}

