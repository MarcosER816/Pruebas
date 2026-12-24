package com.pruebas.posetracker

import android.app.Application
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.util.Size
import androidx.annotation.StringRes
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraState
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.asFlow
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.pruebas.posetracker.camera.Lens
import com.pruebas.posetracker.camera.LensKind
import com.pruebas.posetracker.camera.findLenses
import com.pruebas.posetracker.pose.FrameMeter
import com.pruebas.posetracker.pose.FrameStats
import com.pruebas.posetracker.pose.JointGate
import com.pruebas.posetracker.pose.PoseFrame
import com.pruebas.posetracker.pose.PoseModel
import com.pruebas.posetracker.pose.PoseTracker
import java.util.concurrent.Executors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class UiState(
    val lenses: List<Lens> = emptyList(),
    val selected: Lens? = null,
    val model: PoseModel = PoseModel.PRECISE,
    val stats: FrameStats? = null,
    val usesGpu: Boolean = true,
    val personInView: Boolean = false,
    /** Explains why there is no picture at all. */
    @param:StringRes val fatalError: Int? = null,
    /** A short notice, shown once. */
    @param:StringRes val notice: Int? = null,
)

class PoseViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    /** Changes with every camera image, so the screen reads it only while drawing. */
    private val _pose = MutableStateFlow<PoseFrame?>(null)
    val pose: StateFlow<PoseFrame?> = _pose.asStateFlow()

    /** The model must always be used from the thread that created it. */
    private val analysisThread = Executors.newSingleThreadExecutor()
    private val tracker = PoseTracker(application)
    private val gate = JointGate()
    private val meter = FrameMeter()
    private var lastSeenMs = 0L

    /** The last lens that delivered an image. The app returns to it if another one fails. */
    @Volatile
    private var workingLens: Lens? = null

    init {
        viewModelScope.launch {
            val lenses = ProcessCameraProvider.awaitInstance(application).findLenses()
            for (lens in lenses) Log.i(TAG, "Lens ${lens.id}: ${lens.kind}, ${lens.focalMm} mm")
            _state.update {
                it.copy(
                    lenses = lenses,
                    selected = lenses.firstOrNull { lens -> lens.kind == LensKind.MAIN } ?: lenses.firstOrNull(),
                    fatalError = if (lenses.isEmpty()) R.string.error_no_camera else null,
                )
            }
        }
    }

    fun select(lens: Lens) = _state.update { it.copy(selected = lens) }

    /** Switches between the front camera and the main rear one. */
    fun flip() = _state.update { state ->
        val target = if (state.selected?.kind == LensKind.FRONT) LensKind.MAIN else LensKind.FRONT
        state.copy(selected = state.lenses.firstOrNull { it.kind == target } ?: state.selected)
    }

    fun setModel(model: PoseModel) {
        _state.update { it.copy(model = model, stats = null) }
        analysisThread.execute(::startOver)
    }

    fun noticeShown() = _state.update { it.copy(notice = null) }

    /**
     * Runs [lens] until the caller is cancelled, which happens when another lens is chosen.
     * [context] must be the activity, because the rotation is read from its display.
     */
    suspend fun runCamera(
        lens: Lens,
        context: Context,
        owner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
    ) {
        val firstImage = CompletableDeferred<Unit>()
        val rotation = ContextCompat.getDisplayOrDefault(context).rotation
        val preview = Preview.Builder()
            .setResolutionSelector(fourByThree().build())
            .setTargetRotation(rotation)
            .build()
        preview.surfaceProvider = surfaceProvider

        // The model shrinks the person to 256 x 256, so larger images would only cost time.
        val analysis = ImageAnalysis.Builder()
            .setResolutionSelector(
                fourByThree().setResolutionStrategy(
                    ResolutionStrategy(
                        Size(640, 480),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                    ),
                ).build(),
            )
            .setTargetRotation(rotation)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .setOutputImageRotationEnabled(true)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
        analysis.setAnalyzer(analysisThread) { image ->
            workingLens = lens
            firstImage.complete(Unit)
            // CameraX lines up the next image as soon as this one is closed. Closing it only after
            // the model has finished means that the next one is the newest, not one that waited.
            image.use { analyze(it, lens) }
        }

        val provider = ProcessCameraProvider.awaitInstance(context)
        provider.unbindAll()
        _pose.value = null
        _state.update { it.copy(stats = null, personInView = false, fatalError = null) }
        analysisThread.execute(::startOver)

        val camera = try {
            provider.bindToLifecycle(owner, lens.selector, preview, analysis)
        } catch (e: IllegalArgumentException) {
            return onLensFailed(lens, e)
        } catch (e: IllegalStateException) {
            return onLensFailed(lens, e)
        } catch (e: UnsupportedOperationException) {
            return onLensFailed(lens, e)
        }

        coroutineScope {
            launch {
                displayRotations(context).collect {
                    preview.targetRotation = it
                    analysis.targetRotation = it
                }
            }
            launch {
                val error = camera.cameraInfo.cameraState.asFlow().first { it.error?.code in LENS_ERRORS }.error
                onLensFailed(lens, error?.cause)
            }
            launch {
                // Some phones accept a lens they do not really share, and then never send an image.
                owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    // The model may still be busy with the last lens, which is not this one's fault.
                    withContext(analysisThread.asCoroutineDispatcher()) {}
                    if (withTimeoutOrNull(FIRST_IMAGE_TIMEOUT_MS) { firstImage.await() } == null) {
                        onLensFailed(lens, null)
                    }
                }
            }
        }
    }

    private fun fourByThree() = ResolutionSelector.Builder().setAspectRatioStrategy(
        // Same shape for the preview and the model, so that both see exactly the same area.
        AspectRatioStrategy(AspectRatio.RATIO_4_3, AspectRatioStrategy.FALLBACK_RULE_AUTO),
    )

    /** Takes a lens that does not work off the list and goes back to one that does. */
    private fun onLensFailed(lens: Lens, cause: Throwable?) {
        Log.w(TAG, "Lens ${lens.id} (${lens.kind}) failed", cause)
        val fallback = workingLens.takeIf { it != lens }
        _state.update {
            if (fallback == null) {
                it.copy(fatalError = R.string.error_camera)
            } else {
                it.copy(lenses = it.lenses - lens, selected = fallback, notice = R.string.error_lens)
            }
        }
    }

    /** Keeps the speed and the shown joints of one lens or model out of the next one's. */
    private fun startOver() {
        meter.reset()
        gate.reset()
    }

    private fun analyze(image: ImageProxy, lens: Lens) {
        val upright = image.toBitmap()
        val model = _state.value.model
        val start = SystemClock.uptimeMillis()
        val points = try {
            tracker.detect(upright, model)
        } catch (e: RuntimeException) {
            Log.e(TAG, "The pose model failed", e)
            _state.update { it.copy(fatalError = R.string.error_model) }
            return
        }
        // The lens may have changed while the model worked. Drawing this result over the new
        // lens's picture would put the skeleton in the wrong place.
        if (_state.value.selected != lens) return

        val now = SystemClock.uptimeMillis()
        val mirrored = lens.kind == LensKind.FRONT
        if (points == null) gate.reset()
        _pose.value = points?.let { PoseFrame(it, gate.update(it), upright.width, upright.height, mirrored) }

        // Wait a moment before saying that the person is gone, so the hint does not flicker.
        if (points != null) lastSeenMs = now
        val personInView = now - lastSeenMs < LOST_AFTER_MS
        val stats = meter.onFrame(now, now - start)
        _state.update {
            it.copy(
                stats = stats ?: it.stats,
                usesGpu = tracker.usesGpu,
                personInView = personInView,
                // An image arrived, so a camera that was slow or busy has recovered.
                fatalError = null,
            )
        }
    }

    /** Turning the phone from one landscape side to the other does not restart the activity. */
    private fun displayRotations(context: Context): Flow<Int> = callbackFlow {
        val display = ContextCompat.getDisplayOrDefault(context)
        val manager = context.getSystemService(DisplayManager::class.java)
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                if (displayId == display.displayId) trySend(display.rotation)
            }
        }
        manager.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
        awaitClose { manager.unregisterDisplayListener(listener) }
    }

    override fun onCleared() {
        analysisThread.execute(tracker::close)
        analysisThread.shutdown()
    }

    private companion object {
        const val TAG = "PoseViewModel"
        const val FIRST_IMAGE_TIMEOUT_MS = 5_000L
        const val LOST_AFTER_MS = 800L

        /** Errors that belong to the lens itself. CameraX recovers from the others on its own. */
        val LENS_ERRORS = setOf(CameraState.ERROR_STREAM_CONFIG, CameraState.ERROR_CAMERA_FATAL_ERROR)
    }
}
