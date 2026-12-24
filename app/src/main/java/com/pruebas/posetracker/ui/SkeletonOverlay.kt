package com.pruebas.posetracker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.pruebas.posetracker.pose.FitTransform
import com.pruebas.posetracker.pose.PoseFrame
import com.pruebas.posetracker.pose.Side
import com.pruebas.posetracker.pose.Skeleton
import com.pruebas.posetracker.ui.theme.SkeletonColors

/** Points the model is less sure about are usually hidden or out of view, and would be guesses. */
private const val MIN_VISIBILITY = 0.5f

/**
 * Draws the skeleton over the camera picture. [pose] is a [State] that is read only while drawing,
 * so a new image redraws this canvas without recomposing the screen.
 */
@Composable
fun SkeletonOverlay(pose: State<PoseFrame?>, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val frame = pose.value ?: return@Canvas
        if (frame.points.size < Skeleton.LANDMARK_COUNT) return@Canvas
        val fit = FitTransform(frame.imageWidth, frame.imageHeight, size.width, size.height, frame.mirrored)
        clipRect(fit.left, fit.top, fit.left + fit.width, fit.top + fit.height) {
            drawSkeleton(frame, fit)
        }
    }
}

private fun DrawScope.drawSkeleton(frame: PoseFrame, fit: FitTransform) {
    fun position(index: Int) = Offset(fit.x(frame.points[index].x), fit.y(frame.points[index].y))
    fun visible(index: Int) = frame.points[index].visibility >= MIN_VISIBILITY

    // Someone far away gets thinner lines, so the drawing never hides the body.
    val shoulders = (position(Skeleton.LEFT_SHOULDER) + position(Skeleton.RIGHT_SHOULDER)) / 2f
    val hips = (position(Skeleton.LEFT_HIP) + position(Skeleton.RIGHT_HIP)) / 2f
    val torso = (shoulders - hips).getDistance()
    val line = (torso * 0.035f).coerceIn(2.dp.toPx(), 6.dp.toPx())
    val dot = line * 1.3f
    val border = 1.dp.toPx()

    // The dark outline goes first, to keep the skeleton readable on bright clothes and walls.
    val limbs = Skeleton.limbs.filter { visible(it.from) && visible(it.to) }
    for (limb in limbs) {
        drawLine(
            SkeletonColors.outline, position(limb.from), position(limb.to), line + 2 * border, StrokeCap.Round,
        )
    }
    for (limb in limbs) {
        drawLine(limb.side.color, position(limb.from), position(limb.to), line, StrokeCap.Round)
    }
    for (joint in Skeleton.joints) {
        if (!visible(joint.index)) continue
        val center = position(joint.index)
        drawCircle(SkeletonColors.outline, dot + border, center)
        drawCircle(joint.side.color, dot, center)
    }
}

private val Side.color: Color
    get() = when (this) {
        Side.LEFT -> SkeletonColors.left
        Side.RIGHT -> SkeletonColors.right
        Side.CENTER -> SkeletonColors.center
    }
