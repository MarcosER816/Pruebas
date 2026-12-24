# Pose Tracker

An Android app that follows one person with the camera and draws dots on their joints and lines
along their limbs, live. Everything runs on the phone, and the app has no internet permission.

- Works with the front and rear cameras, and lists every other lens the phone lets apps open.
- The person's left side is cyan and their right side is amber.
- Shows frames per second, the model's time per image, and whether it runs on the GPU or CPU.

It is written for the Poco F7 Ultra (Android 17) and should run on any arm64 phone with Android 9
or later.

## Build

Open the folder in Android Studio, or run this with the Android SDK installed:

```
./gradlew assembleRelease
```

The APK appears in `app/build/outputs/apk/release/`. It is signed with your computer's debug key,
which is enough to install it yourself. Set up a private key before publishing it.

To run the tests: `./gradlew testDebugUnitTest`

## How it works

| Part | File |
|---|---|
| Finding the lenses | `camera/LensCatalog.kt` |
| Running the camera and the model | `PoseViewModel.kt` |
| Finding and following the person | `pose/PoseTracker.kt` |
| Which joints connect | `pose/Skeleton.kt` |
| Drawing | `ui/SkeletonOverlay.kt` |

CameraX sends 640 x 480 images to MediaPipe Pose Landmarker (the Full model), which returns 33
points. The app draws the 23 that describe the body and leaves out the rest of the face.

## Limits

- It follows one person at a time.
- Google recommends the model for people within about 4 metres, with their head visible.
- The dots can trail slightly behind very fast movements.

The model in `app/src/main/assets` comes from
[MediaPipe](https://developers.google.com/edge/mediapipe/solutions/vision/pose_landmarker) and is
licensed under Apache 2.0.
