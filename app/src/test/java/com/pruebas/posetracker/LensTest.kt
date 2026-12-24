package com.pruebas.posetracker

import com.pruebas.posetracker.camera.LensKind
import com.pruebas.posetracker.camera.equivalentFocalLength
import com.pruebas.posetracker.camera.lensKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LensTest {
    @Test
    fun `full-frame sensor keeps its focal length`() {
        assertEquals(50, equivalentFocalLength(50f, 36f, 24f))
    }

    @Test
    fun `small sensor is scaled by its diagonal`() {
        // An 8 x 6 mm sensor has a 10 mm diagonal, so the crop factor is 4.327.
        assertEquals(26, equivalentFocalLength(6f, 8f, 6f))
    }

    @Test
    fun `missing measurements give no focal length`() {
        assertNull(equivalentFocalLength(0f, 8f, 6f))
        assertNull(equivalentFocalLength(6f, 0f, 0f))
    }

    @Test
    fun `lenses are named by focal length`() {
        assertEquals(LensKind.ULTRA_WIDE, lensKind(isFront = false, equivalentFocalMm = 15))
        assertEquals(LensKind.MAIN, lensKind(isFront = false, equivalentFocalMm = 24))
        assertEquals(LensKind.TELEPHOTO, lensKind(isFront = false, equivalentFocalMm = 60))
        assertEquals(LensKind.MAIN, lensKind(isFront = false, equivalentFocalMm = null))
        assertEquals(LensKind.FRONT, lensKind(isFront = true, equivalentFocalMm = 60))
    }
}
