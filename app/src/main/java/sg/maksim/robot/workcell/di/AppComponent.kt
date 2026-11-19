package sg.maksim.robot.workcell.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import dagger.BindsInstance
import dagger.Component
import sg.maksim.robot.workcell.data.CrashReportStore
import javax.inject.Singleton

@Singleton
@Component(
    modules = [
        NetworkModule::class,
        PreferencesModule::class,
        PreferencesBindingsModule::class,
        ValidationModule::class,
        ViewModelModule::class,
    ],
)
interface AppComponent {
    fun viewModelFactory(): ViewModelProvider.Factory

    @Component.Factory
    interface Factory {
        fun create(
            @BindsInstance context: Context,
            @BindsInstance crashReportStore: CrashReportStore,
        ): AppComponent
    }
}
