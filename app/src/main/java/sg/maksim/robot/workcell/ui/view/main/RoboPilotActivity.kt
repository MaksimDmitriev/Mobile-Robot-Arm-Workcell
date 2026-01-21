package sg.maksim.robot.workcell.ui.view.main

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import sg.maksim.robot.workcell.MyApp
import sg.maksim.robot.workcell.ui.base.LocalViewModelFactory
import sg.maksim.robot.workcell.ui.theme.RoboPilotTheme
import javax.inject.Inject

class RoboPilotActivity : ComponentActivity() {

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as MyApp).appComponent.inject(this)
        super.onCreate(savedInstanceState)

        setContent {
            CompositionLocalProvider(LocalViewModelFactory provides viewModelFactory) {
                RoboPilotTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        RoboPilot()
                    }
                }
            }
        }
    }
}
