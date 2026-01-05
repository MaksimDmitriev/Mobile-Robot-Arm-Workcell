// ui/view/main/RoboPilotActivity.kt
package com.example.myapplication.ui.view.main

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.myapplication.MyApp
import com.example.myapplication.ui.theme.RoboPilotTheme
import com.example.myapplication.ui.view.RoboPilotViewModel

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


