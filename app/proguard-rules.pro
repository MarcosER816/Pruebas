# MediaPipe's native code finds these classes and their members by name.
-keep class com.google.mediapipe.** { *; }
-keep class * extends com.google.protobuf.GeneratedMessageLite { *; }
# MediaPipe's logger looks for its own class names on the call stack, and crashes if they change.
-keep class com.google.common.flogger.** { *; }
-dontwarn com.google.mediapipe.**
-dontwarn com.google.ai.edge.litertlm.**
-dontwarn com.google.android.play.**
-dontwarn com.google.auto.value.**
-dontwarn javax.lang.model.**
