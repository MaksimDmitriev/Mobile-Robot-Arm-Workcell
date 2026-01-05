// di/NetworkModule.kt
package com.example.myapplication.di

import com.example.myapplication.data.RobotRepositoryImpl
import com.example.myapplication.domain.RobotRepository
import dagger.Binds
import dagger.Module
import javax.inject.Singleton

@Module
interface NetworkModule {

    @Binds
    @Singleton
    fun providesRobotRepository(impl: RobotRepositoryImpl): RobotRepository
}
