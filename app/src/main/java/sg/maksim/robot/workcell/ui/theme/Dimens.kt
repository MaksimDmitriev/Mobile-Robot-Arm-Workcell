package sg.maksim.robot.workcell.ui.theme

import androidx.compose.ui.unit.dp

object Dimens {

    const val WIDTH_BREAKPOINT_MEDIUM = 600
    const val HEIGHT_BREAKPOINT_MEDIUM = 480
    const val WIDTH_BREAKPOINT_EXPANDED = 840

    // Spacing scale (8dp grid, with 4dp for tiny tweaks)
    val paddingTiny = 4.dp
    val paddingSmall = 8.dp
    val paddingMedium = 16.dp
    val paddingLarge = 24.dp
    val paddingXLarge = 32.dp
    val padding2XLarge = 40.dp

    // Off-grid spacing used by existing UI
    val spacingSmall = paddingSmall + paddingTiny

    // Common component dimensions
    val cornerRadiusSmall = 8.dp
    val cornerRadiusMedium = 12.dp
    val borderThin = 1.dp

    // Screen-level layout
    val screenEdgePaddingCompact = paddingMedium
    val screenEdgePaddingMedium = paddingXLarge
    val screenEdgePaddingExpanded = padding2XLarge
}
