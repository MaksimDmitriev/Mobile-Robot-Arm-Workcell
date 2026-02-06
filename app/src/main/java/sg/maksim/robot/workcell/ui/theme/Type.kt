package sg.maksim.robot.workcell.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val BodyLargeFontSize = 16.sp
private val BodyLargeLineHeight = 24.sp
private val BodyLargeLetterSpacing = 0.5.sp

val CapsLetterSpacing = 1.sp

// Set of Material typography styles to start with
val Typography =
    Typography(
        bodyLarge =
            TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Normal,
                fontSize = BodyLargeFontSize,
                lineHeight = BodyLargeLineHeight,
                letterSpacing = BodyLargeLetterSpacing,
            ),
    )
