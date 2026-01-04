// ui/view/main/components/JointBar.kt
package com.example.myapplication.ui.view.main.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun JointBar(
    jointName: String,
    degrees: Float,
    range: ClosedFloatingPointRange<Float> = -180f..180f
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(jointName, style = MaterialTheme.typography.bodyMedium)
            Text("${"%.1f".format(degrees)}°", style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = ((degrees - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
