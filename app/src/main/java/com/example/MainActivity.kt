package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.ChronosApp

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    configureOneUiDisplayAndRefreshRate()
    setContent {
      ChronosApp()
    }
  }

  private fun configureOneUiDisplayAndRefreshRate() {
    runCatching {
      val attrs = window.attributes
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        attrs.layoutInDisplayCutoutMode =
          WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        attrs.layoutInDisplayCutoutMode =
          WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
      }

      val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        display
      } else {
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay
      }
      if (activeDisplay != null) {
        val currentMode = activeDisplay.mode
        val highestRefreshMode = activeDisplay.supportedModes
          .filter {
            it.physicalWidth == currentMode.physicalWidth &&
              it.physicalHeight == currentMode.physicalHeight
          }
          .maxByOrNull { it.refreshRate }
        if (highestRefreshMode != null && highestRefreshMode.modeId != currentMode.modeId) {
          attrs.preferredDisplayModeId = highestRefreshMode.modeId
        }
      }
      window.attributes = attrs
    }
  }
}
