package com.pruebas.posetracker.camera

import androidx.camera.core.CameraSelector
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class LensKind { ULTRA_WIDE, MAIN, TELEPHOTO, FRONT }

/** A camera the app can ask for. [focalMm] is the 35 mm equivalent, when the phone reports it. */
data class Lens(
    val id: String,
    val kind: LensKind,
    val focalMm: Int?,
    val selector: CameraSelector,
)

private const val FULL_FRAME_DIAGONAL_MM = 43.27f

/** Converts a real focal length to the 35 mm equivalent that phone makers advertise. */
fun equivalentFocalLength(focalMm: Float, sensorWidthMm: Float, sensorHeightMm: Float): Int? {
    val diagonal = hypot(sensorWidthMm, sensorHeightMm)
    if (focalMm <= 0 || diagonal <= 0) return null
    return (focalMm * FULL_FRAME_DIAGONAL_MM / diagonal).roundToInt()
}

fun lensKind(isFront: Boolean, equivalentFocalMm: Int?): LensKind = when {
    isFront -> LensKind.FRONT
    equivalentFocalMm == null -> LensKind.MAIN
    equivalentFocalMm < 20 -> LensKind.ULTRA_WIDE
    equivalentFocalMm > 40 -> LensKind.TELEPHOTO
    else -> LensKind.MAIN
}
