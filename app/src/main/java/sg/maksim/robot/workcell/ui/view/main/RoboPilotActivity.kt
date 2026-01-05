// ui/view/main/RoboPilotActivity.kt
package sg.maksim.robot.workcell.ui.view.main

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import sg.maksim.robot.workcell.MyApp
import sg.maksim.robot.workcell.ui.theme.RoboPilotTheme
import sg.maksim.robot.workcell.ui.view.RoboPilotViewModel

class RoboPilotActivity : ComponentActivity() {
    private lateinit var viewModel: RoboPilotViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Get the app component and inject the ViewModel
        val appComponent = (application as MyApp).appComponent
        viewModel = appComponent.provideRoboPilotViewModel()

        setContent {
            RoboPilotTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    RoboPilot(viewModel)
                }
            }
        }
    }
}


