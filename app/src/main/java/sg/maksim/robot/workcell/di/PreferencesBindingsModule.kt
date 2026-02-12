package sg.maksim.robot.workcell.di

import dagger.Binds
import dagger.Module
import sg.maksim.robot.workcell.data.ConnectionPreferences
import sg.maksim.robot.workcell.data.ConnectionPreferencesImpl
import sg.maksim.robot.workcell.data.ModePreferences
import sg.maksim.robot.workcell.data.ModePreferencesImpl
import javax.inject.Singleton

@Module
interface PreferencesBindingsModule {
    @Binds
    @Singleton
    fun bindModePreferences(impl: ModePreferencesImpl): ModePreferences

    @Binds
    @Singleton
    fun bindConnectionPreferences(impl: ConnectionPreferencesImpl): ConnectionPreferences
}
