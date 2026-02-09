package sg.maksim.robot.workcell.di

import dagger.Module
import dagger.Provides
import sg.maksim.robot.workcell.domain.validation.ConnectionSettingsValidator
import sg.maksim.robot.workcell.domain.validation.DefaultConnectionSettingsValidator
import javax.inject.Singleton

@Module
object ValidationModule {
    @Provides
    @Singleton
    fun provideConnectionSettingsValidator(): ConnectionSettingsValidator = DefaultConnectionSettingsValidator()
}
