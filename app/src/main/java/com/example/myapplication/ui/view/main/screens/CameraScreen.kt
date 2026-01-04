// ui/view/main/screens/CameraScreen.kt
package com.example.myapplication.ui.view.main.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.view.main.components.DataCard

@Composable
fun CameraScreen(
    onCalibrate: () -> Unit,
    onCapture: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DataCard(title = "Preview (Dummy)") {
            Text("Camera feed placeholder")
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Text("Object detection overlay placeholder")
        }

        DataCard(title = "Controls") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onCalibrate) { Text("Calibrate") }
                Button(onClick = onCapture) { Text("Capture") }
            }
        }
    }
}
