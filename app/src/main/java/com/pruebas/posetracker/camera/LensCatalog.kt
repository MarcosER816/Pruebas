package com.pruebas.posetracker.camera

import android.hardware.camera2.CameraCharacteristics
import androidx.camera.camera2.interop.cameraCharacteristics
import androidx.camera.camera2.interop.cameraId
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider

/**
 * Lists the lenses this phone shows to apps.
 *
 * A phone may offer each lens as a camera of its own, or hide several behind one "logical" camera,
 * so both places are searched. Some phones hide lenses from apps altogether, and those cannot
 * appear here.
 */
fun ProcessCameraProvider.findLenses(): List<Lens> {
    val usable = availableCameraInfos.filter {
        it.isFront || it.lensFacing == CameraSelector.LENS_FACING_BACK
    }
    // Android lists the main rear camera before the other rear ones.
    val mainRear = usable.firstOrNull { !it.isFront }
    // Cameras of their own come first, because they are the ones most likely to open. The same
    // lens is often listed twice, and distinctBy keeps the first.
    return (usable + usable.flatMap { it.physicalCameraInfos })
        .map { it.toLens(isMainRear = it === mainRear) }
        .distinctBy { (it.kind == LensKind.FRONT) to it.focalMm }
        .sortedWith(compareBy({ it.kind }, { it.focalMm ?: 0 }))
}

private val CameraInfo.isFront get() = lensFacing == CameraSelector.LENS_FACING_FRONT

private fun CameraInfo.toLens(isMainRear: Boolean): Lens {
    val focal = cameraCharacteristics.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull()
    val sensor = cameraCharacteristics.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
    val equivalent =
        if (focal != null && sensor != null) equivalentFocalLength(focal, sensor.width, sensor.height) else null
    return Lens(
        id = cameraId,
        kind = if (isMainRear) LensKind.MAIN else lensKind(isFront, equivalent),
        focalMm = equivalent,
        selector = cameraSelector,
    )
}
