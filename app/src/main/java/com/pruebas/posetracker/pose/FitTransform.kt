package com.pruebas.posetracker.pose

/**
 * Maps landmark coordinates (0 to 1) onto a view that shows the whole image, centred, with empty
 * bars where the shapes differ. This has to match the preview's FIT_CENTER scaling, or the
 * skeleton would drift away from the body.
 */
class FitTransform(
    imageWidth: Int,
    imageHeight: Int,
    viewWidth: Float,
    viewHeight: Float,
    private val mirrored: Boolean,
) {
    private val scale = minOf(viewWidth / imageWidth, viewHeight / imageHeight)

    val width = imageWidth * scale
    val height = imageHeight * scale
    val left = (viewWidth - width) / 2
    val top = (viewHeight - height) / 2

    fun x(normalized: Float) = left + (if (mirrored) 1 - normalized else normalized) * width

    fun y(normalized: Float) = top + normalized * height
}
