package sg.maksim.robot.workcell.di

import android.content.Context
import dagger.BindsInstance
import dagger.Component
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel
import javax.inject.Singleton

@Singleton
@Component(modules = [NetworkModule::class, PreferencesModule::class])
interface AppComponent {
    fun provideRoboPilotViewModel(): RoboPilotViewModel

    @Component.Factory
    interface Factory {
        fun create(
            @BindsInstance context: Context,
        ): AppComponent
    }
}
