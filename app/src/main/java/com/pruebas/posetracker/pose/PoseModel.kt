package com.pruebas.posetracker.pose

/** The two MediaPipe models in the app. Both return the same 33 landmarks. */
enum class PoseModel(val asset: String) {
    /** About half as many misplaced joints as [FAST] when part of the body is hidden, but slower. */
    PRECISE("pose_landmarker_heavy.task"),
    FAST("pose_landmarker_full.task"),
}
