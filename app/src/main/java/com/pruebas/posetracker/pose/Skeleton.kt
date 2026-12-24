package com.pruebas.posetracker.pose

enum class Side { LEFT, RIGHT, CENTER }

/** A dot to draw. [index] is the point's position in MediaPipe's list of 33 landmarks. */
data class Joint(val index: Int, val side: Side)

/** A line to draw between two landmarks. */
data class Limb(val from: Int, val to: Int, val side: Side)

/**
 * Which of MediaPipe's 33 landmarks are drawn, and how they connect.
 *
 * Left and right are the person's own sides. The eyes, ears and mouth are left out because they
 * crowd the face without describing any movement.
 */
object Skeleton {
    const val LANDMARK_COUNT = 33

    const val NOSE = 0
    const val LEFT_SHOULDER = 11
    const val RIGHT_SHOULDER = 12
    const val LEFT_ELBOW = 13
    const val RIGHT_ELBOW = 14
    const val LEFT_WRIST = 15
    const val RIGHT_WRIST = 16
    const val LEFT_PINKY = 17
    const val RIGHT_PINKY = 18
    const val LEFT_INDEX = 19
    const val RIGHT_INDEX = 20
    const val LEFT_THUMB = 21
    const val RIGHT_THUMB = 22
    const val LEFT_HIP = 23
    const val RIGHT_HIP = 24
    const val LEFT_KNEE = 25
    const val RIGHT_KNEE = 26
    const val LEFT_ANKLE = 27
    const val RIGHT_ANKLE = 28
    const val LEFT_HEEL = 29
    const val RIGHT_HEEL = 30
    const val LEFT_FOOT = 31
    const val RIGHT_FOOT = 32

    val limbs: List<Limb> = listOf(
        // Torso
        Limb(LEFT_SHOULDER, RIGHT_SHOULDER, Side.CENTER),
        Limb(LEFT_HIP, RIGHT_HIP, Side.CENTER),
        Limb(LEFT_SHOULDER, LEFT_HIP, Side.CENTER),
        Limb(RIGHT_SHOULDER, RIGHT_HIP, Side.CENTER),
        // Left arm and hand
        Limb(LEFT_SHOULDER, LEFT_ELBOW, Side.LEFT),
        Limb(LEFT_ELBOW, LEFT_WRIST, Side.LEFT),
        Limb(LEFT_WRIST, LEFT_THUMB, Side.LEFT),
        Limb(LEFT_WRIST, LEFT_INDEX, Side.LEFT),
        Limb(LEFT_WRIST, LEFT_PINKY, Side.LEFT),
        // Right arm and hand
        Limb(RIGHT_SHOULDER, RIGHT_ELBOW, Side.RIGHT),
        Limb(RIGHT_ELBOW, RIGHT_WRIST, Side.RIGHT),
        Limb(RIGHT_WRIST, RIGHT_THUMB, Side.RIGHT),
        Limb(RIGHT_WRIST, RIGHT_INDEX, Side.RIGHT),
        Limb(RIGHT_WRIST, RIGHT_PINKY, Side.RIGHT),
        // Left leg and foot
        Limb(LEFT_HIP, LEFT_KNEE, Side.LEFT),
        Limb(LEFT_KNEE, LEFT_ANKLE, Side.LEFT),
        Limb(LEFT_ANKLE, LEFT_HEEL, Side.LEFT),
        Limb(LEFT_HEEL, LEFT_FOOT, Side.LEFT),
        Limb(LEFT_ANKLE, LEFT_FOOT, Side.LEFT),
        // Right leg and foot
        Limb(RIGHT_HIP, RIGHT_KNEE, Side.RIGHT),
        Limb(RIGHT_KNEE, RIGHT_ANKLE, Side.RIGHT),
        Limb(RIGHT_ANKLE, RIGHT_HEEL, Side.RIGHT),
        Limb(RIGHT_HEEL, RIGHT_FOOT, Side.RIGHT),
        Limb(RIGHT_ANKLE, RIGHT_FOOT, Side.RIGHT),
    )

    val joints: List<Joint> = buildList {
        add(Joint(NOSE, Side.CENTER))
        // From the shoulders down, odd indices are the left side and even ones the right.
        for (index in LEFT_SHOULDER..RIGHT_FOOT) {
            add(Joint(index, if (index % 2 == 1) Side.LEFT else Side.RIGHT))
        }
    }
}
