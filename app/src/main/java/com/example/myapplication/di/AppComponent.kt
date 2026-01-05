// di/AppComponent.kt
package com.example.myapplication.di

import android.content.Context
import com.example.myapplication.ui.view.RoboPilotViewModel
import dagger.BindsInstance
import dagger.Component
import javax.inject.Singleton

@Singleton
@Component(modules = [NetworkModule::class])
interface AppComponent {
    fun provideRoboPilotViewModel(): RoboPilotViewModel

    @Component.Factory
    interface Factory {
        fun create(@BindsInstance context: Context): AppComponent
    }
}

