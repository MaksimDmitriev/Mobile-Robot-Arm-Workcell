package sg.maksim.robot.workcell.di

import dagger.Binds
import dagger.Module
import sg.maksim.robot.workcell.data.preferences.ConnectionPreferences
import sg.maksim.robot.workcell.data.preferences.ConnectionPreferencesImpl
import javax.inject.Singleton

@Module
interface PreferencesBindingsModule {
    @Binds
    @Singleton
    fun bindConnectionPreferences(impl: ConnectionPreferencesImpl): ConnectionPreferences
}
