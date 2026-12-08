package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ClockPreferencesRepository
import com.example.model.ClockThemeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Avengers:Doomsday Clock", appName)
  }

  @Test
  fun `parseThemeJson handles null strings clamps bounds and preserves round trip`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = ClockPreferencesRepository(context)
    val defaults = ClockThemeConfig()

    val raw = """
      {
        "customAppName": null,
        "seedColor": "#16c768",
        "showAmPm": false,
        "aodClockWeight": 1200,
        "aodClockScale": 2.5,
        "aodClockOffsetY": -120.0,
        "alarmTone": null,
        "aodStyle": "unknown_style"
      }
    """.trimIndent()

    val parsed = repo.parseThemeJson(raw).getOrThrow()
    assertEquals(defaults.customAppName, parsed.customAppName)
    assertEquals("#16C768", parsed.seedColorHex)
    assertFalse(parsed.showAmPm)
    assertEquals(900, parsed.aodClockWeight)
    assertEquals(1.35f, parsed.aodClockScale, 0.001f)
    assertEquals(-48f, parsed.aodClockOffsetY, 0.001f)
    assertEquals(defaults.alarmTone, parsed.alarmTone)
    assertEquals(defaults.aodStyle, parsed.aodStyle)

    val encoded = repo.encodeThemeJson(parsed)
    val reparsed = repo.parseThemeJson(encoded).getOrThrow()
    assertEquals(parsed, reparsed)
    assertTrue(repo.parseThemeJson("not json").isFailure)
  }
}
