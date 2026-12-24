package com.pruebas.posetracker

import com.pruebas.posetracker.pose.FitTransform
import com.pruebas.posetracker.pose.FrameMeter
import com.pruebas.posetracker.pose.FrameStats
import com.pruebas.posetracker.pose.Side
import com.pruebas.posetracker.pose.Skeleton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PoseGeometryTest {
    // The Poco F7 Ultra's 1440 x 3200 screen with a portrait 3:4 camera image.
    private fun portrait(mirrored: Boolean) = FitTransform(480, 640, 1440f, 3200f, mirrored)

    @Test
    fun `portrait image fills the width and is centred vertically`() {
        val fit = portrait(mirrored = false)
        assertEquals(0f, fit.x(0f), 0.01f)
        assertEquals(1440f, fit.x(1f), 0.01f)
        assertEquals(640f, fit.y(0f), 0.01f)
        assertEquals(2560f, fit.y(1f), 0.01f)
    }

    @Test
    fun `landscape image fills the height and is centred horizontally`() {
        val fit = FitTransform(640, 480, 3200f, 1440f, mirrored = false)
        assertEquals(640f, fit.x(0f), 0.01f)
        assertEquals(2560f, fit.x(1f), 0.01f)
        assertEquals(1440f, fit.y(1f), 0.01f)
    }

    @Test
    fun `front camera flips left and right only`() {
        val fit = portrait(mirrored = true)
        assertEquals(1440f * 0.75f, fit.x(0.25f), 0.01f)
        assertEquals(portrait(mirrored = false).y(0.25f), fit.y(0.25f), 0.01f)
    }

    @Test
    fun `skeleton only uses landmarks the model returns`() {
        val used = Skeleton.joints.map { it.index } + Skeleton.limbs.flatMap { listOf(it.from, it.to) }
        assertTrue(used.all { it in 0 until Skeleton.LANDMARK_COUNT })
    }

    @Test
    fun `every limb ends on drawn joints of its own side`() {
        val sides = Skeleton.joints.associate { it.index to it.side }
        for (limb in Skeleton.limbs) {
            assertTrue("$limb", limb.from in sides && limb.to in sides)
            if (limb.side != Side.CENTER) {
                assertEquals("$limb", limb.side, sides[limb.from])
                assertEquals("$limb", limb.side, sides[limb.to])
            }
        }
    }

    @Test
    fun `left and right limbs mirror each other`() {
        // Each left landmark is directly before its right partner.
        val left = Skeleton.limbs.filter { it.side == Side.LEFT }.map { it.from + 1 to it.to + 1 }.toSet()
        val right = Skeleton.limbs.filter { it.side == Side.RIGHT }.map { it.from to it.to }.toSet()
        assertEquals(left, right)
    }

    @Test
    fun `meter averages a steady 30 fps`() {
        val meter = FrameMeter(windowMs = 1_000)
        val stats = (0..30).mapNotNull { meter.onFrame(nowMs = it * 1_000L / 30, inferenceMs = 12) }
        assertEquals(listOf(FrameStats(fps = 30, inferenceMs = 12)), stats)
    }

    @Test
    fun `meter ignores the pause before a reset`() {
        val meter = FrameMeter(windowMs = 1_000)
        meter.onFrame(0, 10)
        meter.onFrame(100, 10)
        meter.reset()
        assertNull(meter.onFrame(60_000, 10))
        assertNull(meter.onFrame(60_500, 10))
        assertEquals(FrameStats(fps = 2, inferenceMs = 10), meter.onFrame(61_000, 10))
    }
}
