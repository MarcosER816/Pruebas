package com.pruebas.posetracker.pose

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker

/**
 * Finds one person and follows them from image to image.
 *
 * MediaPipe searches the whole image once, then looks for the person around their last position,
 * and searches again only after losing them. It smooths the points only when it tracks a single
 * person, which is why the limit is one.
 *
 * Every call must come from the same thread, because the GPU context belongs to the thread that
 * created it.
 */
class PoseTracker(private val context: Context) : AutoCloseable {
    private var landmarker: PoseLandmarker? = null
    private var model = PoseModel.PRECISE
    private var lastTimestampMs = 0L

    var usesGpu = true
        private set

    /**
     * Returns the person's landmarks, or null if nobody is in view.
     *
     * @throws RuntimeException if [model] works on neither the GPU nor the CPU.
     */
    fun detect(upright: Bitmap, model: PoseModel): List<PosePoint>? {
        if (model != this.model) {
            close()
            this.model = model
            // The GPU may have refused only the other model.
            usesGpu = true
        }
        return try {
            run(upright)
        } catch (e: RuntimeException) {
            if (!usesGpu) throw e
            Log.w(TAG, "GPU failed, switching to the CPU", e)
            close()
            usesGpu = false
            run(upright)
        }
    }

    private fun run(upright: Bitmap): List<PosePoint>? {
        val landmarker = landmarker ?: create().also { landmarker = it }
        // MediaPipe rejects a timestamp that is not later than the one before.
        lastTimestampMs = maxOf(lastTimestampMs + 1, SystemClock.uptimeMillis())
        val result = landmarker.detectForVideo(BitmapImageBuilder(upright).build(), lastTimestampMs)
        return result.landmarks().firstOrNull()?.map { point ->
            // Visibility alone stays high for points outside the picture. Presence covers those.
            val confidence = minOf(point.visibility().orElse(0f), point.presence().orElse(0f))
            PosePoint(point.x(), point.y(), confidence)
        }
    }

    private fun create(): PoseLandmarker {
        val base = BaseOptions.builder()
            .setModelAssetPath(model.asset)
            .setDelegate(if (usesGpu) Delegate.GPU else Delegate.CPU)
            .build()
        // VIDEO mode returns each result directly. CameraX already drops the images that arrive
        // while the model is busy, so LIVE_STREAM's callbacks would add nothing.
        val options = PoseLandmarker.PoseLandmarkerOptions.builder()
            .setBaseOptions(base)
            .setRunningMode(RunningMode.VIDEO)
            .setNumPoses(1)
            .build()
        return PoseLandmarker.createFromOptions(context, options)
    }

    override fun close() {
        landmarker?.close()
        landmarker = null
    }

    private companion object {
        const val TAG = "PoseTracker"
    }
}
