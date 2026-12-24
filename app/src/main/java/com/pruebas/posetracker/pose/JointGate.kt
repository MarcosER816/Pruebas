package com.pruebas.posetracker.pose

/**
 * Decides which landmarks are sure enough to draw.
 *
 * The model always returns all 33 points, and guesses the ones that are covered or outside the
 * picture. A guess also pulls the joints next to it out of place, so those have to be surer than
 * the rest.
 *
 * Showing a point takes more confidence than keeping it, so points near the limit do not blink.
 */
class JointGate {
    private var shown = List(Skeleton.LANDMARK_COUNT) { false }

    /** Returns, for each of [points], whether to draw it. */
    fun update(points: List<PosePoint>): List<Boolean> {
        val confidence = points.map { if (it.isInPicture()) it.confidence else 0f }
        shown = points.indices.map { index ->
            val besideGuess = neighbours[index].any { confidence[it] < KEEP }
            val limit = (if (shown[index]) KEEP else SHOW) + (if (besideGuess) BESIDE_GUESS else 0f)
            confidence[index] >= limit
        }
        return shown
    }

    /** Forgets the last image. Needed when the person, the lens or the model changes. */
    fun reset() {
        shown = List(Skeleton.LANDMARK_COUNT) { false }
    }

    /** Nothing beyond the edge can be seen, but a joint just past it is still a good estimate. */
    private fun PosePoint.isInPicture() = x in -MARGIN..1 + MARGIN && y in -MARGIN..1 + MARGIN

    private companion object {
        // Chosen by comparing the drawn joints with a second pose model on 35 boxing and gym clips.
        const val SHOW = 0.5f
        const val KEEP = 0.3f
        const val BESIDE_GUESS = 0.3f
        const val MARGIN = 0.1f

        val neighbours: List<List<Int>> = List(Skeleton.LANDMARK_COUNT) { index ->
            Skeleton.limbs.mapNotNull {
                when (index) {
                    it.from -> it.to
                    it.to -> it.from
                    else -> null
                }
            }
        }
    }
}
