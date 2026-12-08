package com.example

import com.example.model.AodClockPosition
import com.example.model.AodClockStyle
import com.example.model.AodOrientationMode
import com.example.model.AodStyle
import com.example.model.AodWallpaperEffect
import com.example.model.AodWallpaperPreset
import com.example.model.ClockThemeConfig
import com.example.model.DialShape
import com.example.model.LockscreenShortcut
import com.example.model.PaletteScheme
import com.example.model.SurfaceMode
import com.example.model.TimeSyncStatus
import com.example.ui.components.computeMaterialShapePoints
import com.example.ui.theme.DynamicColorEngine
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun dynamicColorEngine_generatesDistinctDarkAndLightSurfaces() {
    val dark = DynamicColorEngine.generateColorScheme(
      ClockThemeConfig(seedColorHex = "#8E75FF", scheme = PaletteScheme.EXPRESSIVE, surface = SurfaceMode.DARK),
    )
    val amoled = DynamicColorEngine.generateColorScheme(
      ClockThemeConfig(seedColorHex = "#8E75FF", scheme = PaletteScheme.EXPRESSIVE, surface = SurfaceMode.AMOLED),
    )
    val light = DynamicColorEngine.generateColorScheme(
      ClockThemeConfig(seedColorHex = "#8E75FF", scheme = PaletteScheme.EXPRESSIVE, surface = SurfaceMode.LIGHT),
    )

    assertEquals("#16C768", ClockThemeConfig().seedColorHex)
    assertNotEquals(dark.surface, light.surface)
    assertEquals(0xFF000000.toInt(), amoled.surface.hashCode().let { android.graphics.Color.BLACK }.let {
      if (amoled.surface.red == 0f && amoled.surface.green == 0f && amoled.surface.blue == 0f) android.graphics.Color.BLACK else 0
    })
  }

  @Test
  fun materialShapePoints_alwaysGenerateExpectedSampleCountAndFitCanvasBounds() {
    DialShape.entries.forEach { shape ->
      val pts = computeMaterialShapePoints(shape = shape, cx = 100f, cy = 100f, radius = 86f)
      assertEquals(180, pts.size)
      pts.forEach { p ->
        val dist = hypot((p.x - 100f).toDouble(), (p.y - 100f).toDouble())
        assertTrue("Point for $shape exceeds canvas bounds: $dist", dist <= 95.0)
      }
    }
  }

  @Test
  fun timeSyncDefaults_enableInternetTimeAndOptInAutoTimeZone() {
    val config = ClockThemeConfig()
    val status = TimeSyncStatus()

    assertTrue(config.autoInternetTime)
    assertFalse(config.autoTimeZone)
    assertEquals("Device Clock", status.timeSourceLabel)
    assertFalse(status.isSyncing)
    assertFalse(status.locationPermissionGranted)
  }

  @Test
  fun aodDefaultsAndEnumLookups_resolveSafely() {
    val config = ClockThemeConfig()

    assertEquals("Avengers:Doomsday Clock", config.customAppName)
    assertTrue(config.showAmPm)
    assertEquals(AodOrientationMode.AUTO, config.aodOrientation)
    assertEquals(AodStyle.WALLPAPER, config.aodStyle)
    assertEquals(AodClockStyle.EDITORIAL, config.aodClockStyle)
    assertEquals(AodClockPosition.CENTER, config.aodClockPosition)
    assertEquals(1.0f, config.aodClockScale, 0.001f)
    assertEquals(700, config.aodClockWeight)
    assertEquals(0f, config.aodClockOffsetY, 0.001f)
    assertTrue(config.aodAdaptToWallpaper)
    assertEquals(-1, config.aodColorPaletteIndex)
    assertEquals(AodWallpaperPreset.DOOMSDAY_NEBULA, config.aodWallpaper)
    assertEquals(AodWallpaperEffect.NONE, config.aodWallpaperEffect)
    assertTrue(config.aodKeepScreenOn)
    assertFalse(config.aodNightRedMode)
    assertTrue(config.aodShowNextAlarmWidget)
    assertTrue(config.aodShowWorldCityWidget)
    assertEquals(LockscreenShortcut.ALARMS, config.aodLeftShortcut)
    assertEquals(LockscreenShortcut.TIMER, config.aodRightShortcut)

    assertEquals(AodOrientationMode.HORIZONTAL, AodOrientationMode.fromId("horizontal"))
    assertEquals(AodOrientationMode.AUTO, AodOrientationMode.fromId("unknown"))
    assertEquals(AodStyle.STANDBY, AodStyle.fromId("standby"))
    assertEquals(AodStyle.WALLPAPER, AodStyle.fromId("unknown"))
    assertEquals(AodClockStyle.STACKED_BOLD, AodClockStyle.fromId("stacked"))
    assertEquals(AodClockStyle.ANALOG_MINIMAL, AodClockStyle.fromId("analog"))
    assertEquals(AodClockStyle.EDITORIAL, AodClockStyle.fromId("unknown"))
    assertEquals(AodClockPosition.TOP, AodClockPosition.fromId("top"))
    assertEquals(AodClockPosition.CENTER, AodClockPosition.fromId("unknown"))
    assertEquals(AodWallpaperPreset.EMERALD_AURORA, AodWallpaperPreset.fromId("emerald_aurora"))
    assertEquals(AodWallpaperPreset.DOOMSDAY_NEBULA, AodWallpaperPreset.fromId("unknown"))
    assertEquals(AodWallpaperEffect.FRAME, AodWallpaperEffect.fromId("frame"))
    assertEquals(AodWallpaperEffect.NONE, AodWallpaperEffect.fromId("unknown"))
    assertEquals(LockscreenShortcut.STOPWATCH, LockscreenShortcut.fromId("stopwatch"))
    assertEquals(LockscreenShortcut.NONE, LockscreenShortcut.fromId("unknown"))
  }
}
