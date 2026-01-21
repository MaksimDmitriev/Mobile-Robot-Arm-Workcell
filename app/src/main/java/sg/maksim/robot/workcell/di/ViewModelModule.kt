package sg.maksim.robot.workcell.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dagger.Binds
import dagger.Module
import dagger.multibindings.IntoMap
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel

@Module
abstract class ViewModelModule {

    @Binds
    abstract fun bindViewModelFactory(factory: ViewModelFactory): ViewModelProvider.Factory

    @Binds
    @IntoMap
    @ViewModelKey(RoboPilotViewModel::class)
    abstract fun bindRoboPilotViewModel(viewModel: RoboPilotViewModel): ViewModel
}
