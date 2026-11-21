package sg.maksim.robot.workcell.ui.view.main

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import sg.maksim.robot.workcell.ui.base.LocalViewModelFactory
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme
import sg.maksim.robot.workcell.util.MyApp

class WorkcellActivity : ComponentActivity() {
    lateinit var viewModelFactory: ViewModelProvider.Factory

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        viewModelFactory = (application as MyApp).appComponent.viewModelFactory()
        super.onCreate(savedInstanceState)

        setContent {
            CompositionLocalProvider(LocalViewModelFactory provides viewModelFactory) {
                WorkcellTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        WorkcellApp()
                    }
                }
            }
        }
    }
}
