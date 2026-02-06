package sg.maksim.robot.workcell.ui.theme

import androidx.compose.ui.unit.dp

object Dimens {
    // Window size class breakpoints (dp)
    // Matches Material's canonical breakpoints: compact < 600, medium 600–839, expanded >= 840.
    const val widthBreakpointMedium = 600
    const val widthBreakpointExpanded = 840

    // Spacing scale (8dp grid, with 4dp for tiny tweaks)
    val paddingTiny = 4.dp
    val paddingSmall = 8.dp
    val paddingMedium = 16.dp
    val paddingLarge = 24.dp
    val paddingXLarge = 32.dp
    val padding2XLarge = 40.dp

    // Off-grid spacing used by existing UI
    val spacingSmall = paddingSmall + paddingTiny

    // Screen-level layout
    val screenEdgePaddingCompact = paddingMedium
    val screenEdgePaddingMedium = paddingXLarge
    val screenEdgePaddingExpanded = padding2XLarge
    val screenMaxWidthExpanded = 840.dp

    // Common component dimensions
    val cornerRadiusSmall = 8.dp
    val cornerRadiusMedium = 12.dp
    val borderThin = 1.dp
}
