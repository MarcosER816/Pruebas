package com.pruebas.posetracker

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pruebas.posetracker.ui.CameraPermissionGate
import com.pruebas.posetracker.ui.PoseScreen
import com.pruebas.posetracker.ui.theme.PoseTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is always dark, so the system bar icons have to stay light.
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)
        setContent {
            PoseTrackerTheme {
                CameraPermissionGate { PoseScreen() }
            }
        }
    }
}
