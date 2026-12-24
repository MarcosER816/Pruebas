package com.pruebas.posetracker.pose

/**
 * One landmark. [x] and [y] run from 0 to 1 across the upright camera image, and [confidence] is
 * how sure the model is, from 0 to 1, that the point is really there to see.
 */
data class PosePoint(val x: Float, val y: Float, val confidence: Float)

/**
 * The person found in one camera image. [shown] says which of [points] to draw, and [mirrored] is
 * true for the front camera.
 */
class PoseFrame(
    val points: List<PosePoint>,
    val shown: List<Boolean>,
    val imageWidth: Int,
    val imageHeight: Int,
    val mirrored: Boolean,
)
