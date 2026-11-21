package sg.maksim.robot.workcell.ui.view.main.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import sg.maksim.robot.workcell.domain.model.AutoMilestone
import sg.maksim.robot.workcell.ui.theme.Cyan500
import sg.maksim.robot.workcell.ui.theme.Slate100
import sg.maksim.robot.workcell.ui.theme.Slate800
import sg.maksim.robot.workcell.ui.theme.isAutoDarkTheme
import kotlin.math.roundToInt

private val PoseConverter =
    TwoWayConverter<AutoArmPose, AnimationVector2D>(
        convertToVector = { AnimationVector2D(it.shoulder, it.elbow) },
        convertFromVector = { AutoArmPose(it.v1, it.v2) },
    )

@Composable
internal fun AutoArm(
    phase: AutoControlPhase,
    milestone: AutoMilestone?,
    mapSize: AutoMapSize,
    modifier: Modifier = Modifier,
) {
    val motion = AutoArmMotion.forPhase(phase, milestone)
    val playing = phase == AutoControlPhase.Running || phase == AutoControlPhase.ReturningHome
    val layoutDirection = LocalLayoutDirection.current
    val confirmedPose = motion.confirmedDirection.poseIn(layoutDirection)
    val animation = remember(layoutDirection) { Animatable(confirmedPose, PoseConverter) }
    LaunchedEffect(motion, playing, layoutDirection) {
        if (playing) {
            for (move in motion.moves) {
                animation.animateTo(move.direction.poseIn(layoutDirection), tween(move.durationMillis))
            }
        } else {
            animation.snapTo(confirmedPose)
        }
    }

    val art = mapSize.arm.painter()
    val deckColor = if (isAutoDarkTheme()) Slate800 else Slate100
    Image(
        painter = art,
        contentDescription = null,
        modifier =
            modifier.drawWithContent {
                drawContent()
                val pose = if (playing) animation.value else confirmedPose
                if (pose != AutoArmDirection.Home.pose && !size.isEmpty()) {
                    val fit = ContentScale.Fit.computeScaleFactor(art.intrinsicSize, size)
                    val artSize = Size(art.intrinsicSize.width * fit.scaleX, art.intrinsicSize.height * fit.scaleY)
                    val origin =
                        Alignment.Center.align(
                            IntSize(artSize.width.roundToInt(), artSize.height.roundToInt()),
                            IntSize(size.width.roundToInt(), size.height.roundToInt()),
                            layoutDirection,
                        )
                    withTransform({
                        translate(origin.x.toFloat(), origin.y.toFloat())
                        scale(artSize.width / ART_WIDTH, artSize.height / ART_HEIGHT, pivot = Offset.Zero)
                    }) {
                        clipRect(right = ART_WIDTH, bottom = ART_HEIGHT) {
                            drawPointingArm(pose, deckColor)
                        }
                    }
                }
            },
    )
}

private fun AutoArmDirection.poseIn(layoutDirection: LayoutDirection): AutoArmPose =
    if (layoutDirection == LayoutDirection.Rtl) mirrored.pose else pose

private const val ART_WIDTH = 592f
private const val ART_HEIGHT = 680f
private const val UPPER_LINK = 162.83f
private const val LOWER_LINK = 189.50f
private const val LINK_WIDTH = 36f

@Suppress("MagicNumber") // Geometry measured in the original robot artwork's coordinate system.
private fun DrawScope.drawPointingArm(
    pose: AutoArmPose,
    deckColor: Color,
) {
    // Cover the printed links inside the flat inset. The original chassis and its outline remain visible.
    drawRect(deckColor, topLeft = Offset(178f, 110f), size = Size(229f, 410f))
    translate(296f, 440f) {
        rotate(pose.shoulder, pivot = Offset.Zero) {
            drawLine(Cyan500, Offset.Zero, Offset(UPPER_LINK, 0f), strokeWidth = LINK_WIDTH)
            translate(left = UPPER_LINK) {
                rotate(pose.elbow, pivot = Offset.Zero) {
                    drawLine(Cyan500, Offset.Zero, Offset(LOWER_LINK, 0f), strokeWidth = LINK_WIDTH)
                    val tip = Offset(LOWER_LINK - 28f, -28f)
                    val gripper = Size(56f, 56f)
                    val corner = CornerRadius(5f)
                    drawRoundRect(deckColor, tip, gripper, corner)
                    drawRoundRect(Cyan500, tip, gripper, corner, style = Stroke(12f))
                }
                drawCircle(deckColor, radius = 32f, center = Offset.Zero)
                drawCircle(Cyan500, radius = 32f, center = Offset.Zero, style = Stroke(12f))
            }
        }
        drawCircle(deckColor, radius = 68f, center = Offset.Zero)
        drawCircle(Cyan500, radius = 68f, center = Offset.Zero, style = Stroke(12f))
        drawCircle(Cyan500, radius = 24f, center = Offset.Zero)
    }
}
