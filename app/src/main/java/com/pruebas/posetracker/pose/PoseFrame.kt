package com.pruebas.posetracker.pose

/**
 * One landmark. [x] and [y] run from 0 to 1 across the upright camera image, and [visibility] is
 * how sure the model is that the point is in view rather than hidden.
 */
data class PosePoint(val x: Float, val y: Float, val visibility: Float)

/** The person found in one camera image. [mirrored] is true for the front camera. */
class PoseFrame(
    val points: List<PosePoint>,
    val imageWidth: Int,
    val imageHeight: Int,
    val mirrored: Boolean,
)
