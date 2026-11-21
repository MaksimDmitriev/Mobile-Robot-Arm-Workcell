package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import sg.maksim.robot.workcell.R
import sg.maksim.robot.workcell.ui.theme.isAutoDarkTheme

internal enum class AutoArtwork(
    @param:DrawableRes private val light: Int,
    @param:DrawableRes private val dark: Int,
) {
    Arm(R.drawable.auto_arm, R.drawable.auto_arm_dark),
    ArmMedium(R.drawable.auto_arm_medium, R.drawable.auto_arm_medium_dark),
    ArmCompact(R.drawable.auto_arm_compact, R.drawable.auto_arm_compact_dark),
    Cube(R.drawable.auto_cube, R.drawable.auto_cube_dark),
    EmptyCube(R.drawable.auto_cube_empty, R.drawable.auto_cube_empty_dark),
    PickingCube(R.drawable.auto_cube_picking, R.drawable.auto_cube_picking_dark),
    PlacedCube(R.drawable.auto_cube_placed, R.drawable.auto_cube_placed_dark),
    ;

    @Composable
    fun painter(): Painter = painterResource(if (isAutoDarkTheme()) dark else light)

    @Composable
    fun Draw(modifier: Modifier) {
        Image(
            painter = painter(),
            contentDescription = null,
            modifier = modifier,
        )
    }
}
