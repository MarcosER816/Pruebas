package com.pruebas.posetracker

import com.pruebas.posetracker.pose.JointGate
import com.pruebas.posetracker.pose.PosePoint
import com.pruebas.posetracker.pose.Skeleton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JointGateTest {
    private val gate = JointGate()

    /** Shows a person who is fully in view, apart from the [exceptions]. */
    private fun update(vararg exceptions: Pair<Int, Float>): List<Boolean> {
        val changed = exceptions.toMap()
        return gate.update(List(Skeleton.LANDMARK_COUNT) { PosePoint(0.5f, 0.5f, changed[it] ?: 1f) })
    }

    @Test
    fun `everything is drawn when the whole body is in view`() {
        assertTrue(update().all { it })
    }

    @Test
    fun `a guessed joint is hidden and the sure ones around it stay`() {
        val shown = update(Skeleton.LEFT_WRIST to 0.1f)
        assertEquals(listOf(Skeleton.LEFT_WRIST), shown.indices.filterNot { shown[it] })
    }

    @Test
    fun `a doubtful joint is hidden only beside a guessed one`() {
        update()
        assertTrue(update(Skeleton.LEFT_ELBOW to 0.5f)[Skeleton.LEFT_ELBOW])
        assertFalse(update(Skeleton.LEFT_ELBOW to 0.5f, Skeleton.LEFT_WRIST to 0.1f)[Skeleton.LEFT_ELBOW])
    }

    @Test
    fun `a joint near the limit does not blink`() {
        val confidences = listOf(0.45f, 0.55f, 0.45f, 0.35f, 0.45f, 0.25f, 0.45f, 0.55f)
        val shown = confidences.map { update(Skeleton.NOSE to it)[Skeleton.NOSE] }
        assertEquals(listOf(false, true, true, true, true, false, false, true), shown)
    }

    @Test
    fun `a joint outside the picture is never drawn, however sure the model is`() {
        val points = MutableList(Skeleton.LANDMARK_COUNT) { PosePoint(0.5f, 0.5f, 1f) }
        points[Skeleton.LEFT_ANKLE] = PosePoint(0.5f, 1.3f, 1f)
        points[Skeleton.RIGHT_ANKLE] = PosePoint(0.5f, 1.05f, 1f)
        val shown = gate.update(points)
        assertFalse(shown[Skeleton.LEFT_ANKLE])
        assertTrue(shown[Skeleton.RIGHT_ANKLE])
    }

    @Test
    fun `reset forgets which joints were shown`() {
        update()
        gate.reset()
        assertFalse(update(Skeleton.NOSE to 0.4f)[Skeleton.NOSE])
    }
}
