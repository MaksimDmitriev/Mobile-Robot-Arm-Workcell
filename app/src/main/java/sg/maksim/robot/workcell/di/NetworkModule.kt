package sg.maksim.robot.workcell.di

import dagger.Binds
import dagger.Module
import sg.maksim.robot.workcell.data.RobotRepositoryImpl
import sg.maksim.robot.workcell.domain.repository.RobotRepository
import javax.inject.Singleton
import javax.inject.Named

@Module
interface NetworkModule {
    @Binds
    @Singleton
    fun providesRobotRepository(impl: RobotRepositoryImpl): RobotRepository
}
