package com.example.model

enum class ClockTab(val label: String) {
  CLOCK("Clock"),
  ALARMS("Alarms"),
  TIMER("Timer"),
  STOPWATCH("Stopwatch"),
}

enum class PaletteScheme(val id: String, val label: String) {
  EXPRESSIVE("expressive", "Expressive"),
  VIBRANT("vibrant", "Vibrant"),
  TONAL("tonal", "Tonal"),
  MONO("mono", "Mono");

  companion object {
    fun fromId(id: String): PaletteScheme = entries.firstOrNull { it.id == id } ?: EXPRESSIVE
  }
}

enum class SurfaceMode(val id: String, val label: String) {
  DARK("dark", "Dark"),
  AMOLED("amoled", "AMOLED"),
  LIGHT("light", "Light");

  companion object {
    fun fromId(id: String): SurfaceMode = entries.firstOrNull { it.id == id } ?: DARK
  }
}

enum class DialShape(val id: String, val label: String) {
  COOKIE_9("cookie9", "Cookie 9"),
  CLOVER_4("clover4", "Clover 4"),
  FLOWER("flower", "Flower"),
  SOFT_BURST("softBurst", "Burst"),
  SUNNY("sunny", "Sunny"),
  SQUIRCLE("squircle", "Squircle"),
  CIRCLE("circle", "Circle");

  fun next(): DialShape = entries[(ordinal + 1) % entries.size]

  companion object {
    fun fromId(id: String): DialShape = entries.firstOrNull { it.id == id } ?: COOKIE_9
  }
}

enum class ClockLayout(val id: String, val label: String) {
  HYBRID("hybrid", "Hybrid"),
  ANALOG("analog", "Analog"),
  DIGITAL("digital", "Digital");

  companion object {
    fun fromId(id: String): ClockLayout = entries.firstOrNull { it.id == id } ?: HYBRID
  }
}

enum class HandStyle(val id: String, val label: String) {
  CHUNKY("chunky", "Chunky"),
  NEEDLE("needle", "Needle"),
  ORBIT("orbit", "Orbit");

  companion object {
    fun fromId(id: String): HandStyle = entries.firstOrNull { it.id == id } ?: CHUNKY
  }
}

enum class SweepMode(val id: String, val label: String) {
  SMOOTH("smooth", "Sweep"),
  TICK("tick", "Tick");

  companion object {
    fun fromId(id: String): SweepMode = entries.firstOrNull { it.id == id } ?: SMOOTH
  }
}

enum class FontPersonality(val id: String, val label: String) {
  FLEX("flex", "Flex"),
  OUTFIT("outfit", "Round"),
  SERIF("serif", "Serif"),
  MONO("mono", "Mono");

  companion object {
    fun fromId(id: String): FontPersonality = entries.firstOrNull { it.id == id } ?: FLEX
  }
}

enum class CornerStyle(val id: String, val label: String) {
  EXPRESSIVE("expressive", "Expressive"),
  SOFT("soft", "Soft"),
  SHARP("sharp", "Sharp");

  companion object {
    fun fromId(id: String): CornerStyle = entries.firstOrNull { it.id == id } ?: EXPRESSIVE
  }
}

enum class AodOrientationMode(val id: String, val label: String) {
  AUTO("auto", "Auto"),
  VERTICAL("vertical", "Vertical"),
  HORIZONTAL("horizontal", "Horizontal");

  companion object {
    fun fromId(id: String): AodOrientationMode = entries.firstOrNull { it.id == id } ?: AUTO
  }
}

enum class AodStyle(val id: String, val label: String) {
  WALLPAPER("wallpaper", "Full"),
  STANDBY("standby", "Edge Glow"),
  MEGA_TYPE("mega", "Split"),
  OLED_MINIMAL("oled", "Pure OLED");

  companion object {
    fun fromId(id: String): AodStyle = entries.firstOrNull { it.id == id } ?: WALLPAPER
  }
}

enum class AodClockStyle(val id: String, val label: String) {
  EDITORIAL("editorial", "One UI Serif"),
  STACKED_BOLD("stacked", "Stacked"),
  ADAPTIVE_ROUND("round", "Round"),
  GLOW_OUTLINE("outline", "Glass Outline"),
  ANALOG_MINIMAL("analog", "One UI Analog"),
  MINIMAL_LINE("minimal", "Hairline"),
  CLASSIC_DIGITAL("classic", "Classic");

  companion object {
    fun fromId(id: String): AodClockStyle = entries.firstOrNull { it.id == id } ?: EDITORIAL
  }
}

enum class AodClockPosition(val id: String, val label: String) {
  TOP("top", "Upper"),
  CENTER("center", "Center"),
  BOTTOM("bottom", "Lower");

  companion object {
    fun fromId(id: String): AodClockPosition = entries.firstOrNull { it.id == id } ?: CENTER
  }
}

enum class AodWallpaperPreset(val id: String, val label: String) {
  DOOMSDAY_NEBULA("doomsday_nebula", "Doomsday Nebula"),
  EMERALD_AURORA("emerald_aurora", "Emerald Aurora"),
  OBSIDIAN_RIDGE("obsidian_ridge", "Obsidian Ridge"),
  CUSTOM_PHOTO("custom", "My Photo"),
  PURE_BLACK("none", "Pure Black");

  companion object {
    fun fromId(id: String): AodWallpaperPreset = entries.firstOrNull { it.id == id } ?: DOOMSDAY_NEBULA
  }
}

enum class AodWallpaperEffect(val id: String, val label: String) {
  NONE("none", "Original"),
  BLUR("blur", "Blur"),
  FRAME("frame", "Frame"),
  DUOTONE("duotone", "Mono Tint");

  companion object {
    fun fromId(id: String): AodWallpaperEffect = entries.firstOrNull { it.id == id } ?: NONE
  }
}

enum class LockscreenShortcut(val id: String, val label: String) {
  ALARMS("alarms", "Alarms"),
  TIMER("timer", "Timer"),
  STOPWATCH("stopwatch", "Stopwatch"),
  WORLD_CLOCK("world", "Cities"),
  AOD("aod", "AOD"),
  NONE("none", "Off");

  companion object {
    fun fromId(id: String): LockscreenShortcut = entries.firstOrNull { it.id == id } ?: NONE
  }
}

data class ClockThemeConfig(
  val customAppName: String = "Avengers:Doomsday Clock",
  val seedColorHex: String = "#16C768",
  val scheme: PaletteScheme = PaletteScheme.EXPRESSIVE,
  val surface: SurfaceMode = SurfaceMode.DARK,
  val shape: DialShape = DialShape.COOKIE_9,
  val layout: ClockLayout = ClockLayout.HYBRID,
  val handStyle: HandStyle = HandStyle.CHUNKY,
  val sweepMode: SweepMode = SweepMode.SMOOTH,
  val font: FontPersonality = FontPersonality.FLEX,
  val clockWeight: Int = 700,
  val roundness: CornerStyle = CornerStyle.EXPRESSIVE,
  val use24h: Boolean = false,
  val showAmPm: Boolean = true,
  val showSeconds: Boolean = true,
  val showNumbers: Boolean = true,
  val alarmTone: String = "marimba",
  val autoInternetTime: Boolean = true,
  val autoTimeZone: Boolean = false,
  val aodOrientation: AodOrientationMode = AodOrientationMode.AUTO,
  val aodStyle: AodStyle = AodStyle.WALLPAPER,
  val aodClockStyle: AodClockStyle = AodClockStyle.EDITORIAL,
  val aodClockPosition: AodClockPosition = AodClockPosition.CENTER,
  val aodClockScale: Float = 1.0f,
  val aodClockWeight: Int = 700,
  val aodClockOffsetY: Float = 0f,
  val aodAdaptToWallpaper: Boolean = true,
  val aodColorPaletteIndex: Int = -1,
  val aodWallpaper: AodWallpaperPreset = AodWallpaperPreset.DOOMSDAY_NEBULA,
  val aodWallpaperEffect: AodWallpaperEffect = AodWallpaperEffect.NONE,
  val aodHasCustomWallpaper: Boolean = false,
  val aodWallpaperBrightness: Float = 0.48f,
  val aodNightRedMode: Boolean = false,
  val aodKeepScreenOn: Boolean = true,
  val aodShowNextAlarmWidget: Boolean = true,
  val aodShowWorldCityWidget: Boolean = true,
  val aodLeftShortcut: LockscreenShortcut = LockscreenShortcut.ALARMS,
  val aodRightShortcut: LockscreenShortcut = LockscreenShortcut.TIMER,
)

data class BatteryStatus(
  val percent: Int = 100,
  val isCharging: Boolean = false,
)

data class TimeSyncStatus(
  val activeTimeZoneId: String = java.util.TimeZone.getDefault().id,
  val detectedPlaceName: String? = null,
  val internetOffsetMs: Long = 0L,
  val roundTripMs: Long? = null,
  val timeSourceLabel: String = "Device Clock",
  val locationSourceLabel: String? = null,
  val lastSyncUtcMillis: Long? = null,
  val isSyncing: Boolean = false,
  val locationPermissionGranted: Boolean = false,
  val permissionDeniedNotice: Boolean = false,
)

data class CuratedPreset(
  val name: String,
  val seedColorHex: String,
  val scheme: PaletteScheme,
  val surface: SurfaceMode,
  val shape: DialShape,
  val font: FontPersonality,
)

data class WorldCity(
  val name: String,
  val timeZoneId: String,
)

data class AlarmItem(
  val id: Long,
  val hour: Int,
  val minute: Int,
  val label: String,
  val days: List<Int>,
  val enabled: Boolean,
)

data class StopwatchLap(
  val number: Int,
  val splitMs: Long,
  val totalMs: Long,
)

data class RingingAlert(
  val title: String,
  val subtitle: String,
)

object ClockCatalogs {
  val SEED_SWATCHES = listOf(
    "#16C768",
    "#8E75FF",
    "#FF6B57",
    "#2DD4BF",
    "#FFB020",
    "#EC4899",
    "#3B82F6",
    "#84CC16",
  )

  val CURATED_PRESETS = listOf(
    CuratedPreset(
      name = "Doomsday Green",
      seedColorHex = "#16C768",
      scheme = PaletteScheme.EXPRESSIVE,
      surface = SurfaceMode.DARK,
      shape = DialShape.COOKIE_9,
      font = FontPersonality.FLEX,
    ),
    CuratedPreset(
      name = "Expressive Iris",
      seedColorHex = "#8E75FF",
      scheme = PaletteScheme.EXPRESSIVE,
      surface = SurfaceMode.DARK,
      shape = DialShape.FLOWER,
      font = FontPersonality.FLEX,
    ),
    CuratedPreset(
      name = "Pixel Coral",
      seedColorHex = "#FF6B57",
      scheme = PaletteScheme.VIBRANT,
      surface = SurfaceMode.LIGHT,
      shape = DialShape.CLOVER_4,
      font = FontPersonality.OUTFIT,
    ),
    CuratedPreset(
      name = "Solar Citrus",
      seedColorHex = "#FFB020",
      scheme = PaletteScheme.VIBRANT,
      surface = SurfaceMode.AMOLED,
      shape = DialShape.SUNNY,
      font = FontPersonality.OUTFIT,
    ),
    CuratedPreset(
      name = "Editorial Ink",
      seedColorHex = "#E2E2E2",
      scheme = PaletteScheme.MONO,
      surface = SurfaceMode.AMOLED,
      shape = DialShape.SQUIRCLE,
      font = FontPersonality.SERIF,
    ),
    CuratedPreset(
      name = "Oceanic Slate",
      seedColorHex = "#38BDF8",
      scheme = PaletteScheme.TONAL,
      surface = SurfaceMode.LIGHT,
      shape = DialShape.SOFT_BURST,
      font = FontPersonality.MONO,
    ),
  )

  val DEFAULT_CITIES = listOf(
    WorldCity("Tokyo", "Asia/Tokyo"),
    WorldCity("London", "Europe/London"),
    WorldCity("New York", "America/New_York"),
  )

  val CITY_CATALOG = listOf(
    WorldCity("Bengaluru", "Asia/Kolkata"),
    WorldCity("New Delhi", "Asia/Kolkata"),
    WorldCity("Tokyo", "Asia/Tokyo"),
    WorldCity("Seoul", "Asia/Seoul"),
    WorldCity("Singapore", "Asia/Singapore"),
    WorldCity("Dubai", "Asia/Dubai"),
    WorldCity("Sydney", "Australia/Sydney"),
    WorldCity("London", "Europe/London"),
    WorldCity("Paris", "Europe/Paris"),
    WorldCity("Berlin", "Europe/Berlin"),
    WorldCity("Zurich", "Europe/Zurich"),
    WorldCity("New York", "America/New_York"),
    WorldCity("San Francisco", "America/Los_Angeles"),
    WorldCity("Toronto", "America/Toronto"),
    WorldCity("São Paulo", "America/Sao_Paulo"),
    WorldCity("Cairo", "Africa/Cairo"),
  )

  val DEFAULT_ALARMS = listOf(
    AlarmItem(
      id = 1L,
      hour = 7,
      minute = 0,
      label = "Morning Routine",
      days = listOf(1, 2, 3, 4, 5),
      enabled = true,
    ),
    AlarmItem(
      id = 2L,
      hour = 9,
      minute = 30,
      label = "Weekend Brunch",
      days = listOf(0, 6),
      enabled = false,
    ),
  )

  val TIMER_PRESETS_SECONDS = listOf(60, 300, 600, 900, 1500)
}
