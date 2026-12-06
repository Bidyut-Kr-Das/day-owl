package com.example.dayowl.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Graphite palette from the shared-listening reference spec. Blue-tinted graphite neutrals;
 * blue is joining/listening, orange is hosting, lavender is an active listen, red stops. Green is
 * not a scheme role: it means "this is live right now" and only [Live] may draw it.
 */

// Dark: the primary design.
val DarkBackground = Color(0xFF171820)
val DarkSurface = Color(0xFF171820)
val DarkSurfaceContainerLow = Color(0xFF20222D)
val DarkSurfaceContainer = Color(0xFF262936)
val DarkSurfaceContainerHigh = Color(0xFF303342)
val DarkSurfaceContainerHighest = Color(0xFF3A3E50)
val DarkOnSurface = Color(0xFFF5F5FA)
val DarkOnSurfaceVariant = Color(0xFFA8ADBE)
val DarkOutline = Color(0xFF4C5064)
val DarkOutlineVariant = Color(0xFF34374A)

val DarkPrimary = Color(0xFF5795FF)
val DarkOnPrimary = Color(0xFF071A3D)
val DarkPrimaryContainer = Color(0xFF1F3566)
val DarkOnPrimaryContainer = Color(0xFFD9E3FF)
val DarkSecondary = Color(0xFFA4ACF4)
val DarkOnSecondary = Color(0xFF151B4A)
val DarkSecondaryContainer = Color(0xFF2E3466)
val DarkOnSecondaryContainer = Color(0xFFE0E2FF)
val DarkTertiary = Color(0xFFFFA83D)
val DarkOnTertiary = Color(0xFF3A2300)
val DarkTertiaryContainer = Color(0xFF5A3A00)
val DarkOnTertiaryContainer = Color(0xFFFFDDB3)
val DarkError = Color(0xFFE45151)
val DarkOnError = Color(0xFFFFFFFF)
val DarkErrorContainer = Color(0xFF5C1A17)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

// Light: derived from the dark scheme, kept working but not the primary design.
val LightBackground = Color(0xFFF5F6FA)
val LightSurface = Color(0xFFF5F6FA)
val LightSurfaceContainerLow = Color(0xFFF0F1F6)
val LightSurfaceContainer = Color(0xFFFFFFFF)
val LightSurfaceContainerHigh = Color(0xFFE8EAF1)
val LightSurfaceContainerHighest = Color(0xFFE1E4EC)
val LightOnSurface = Color(0xFF181A20)
val LightOnSurfaceVariant = Color(0xFF545A66)
val LightOutline = Color(0xFF7D8390)
val LightOutlineVariant = Color(0xFFD7DAE3)

val LightPrimary = Color(0xFF2F62D8)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD9E3FF)
val LightOnPrimaryContainer = Color(0xFF001A43)
val LightSecondary = Color(0xFF5A63C4)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFE0E2FF)
val LightOnSecondaryContainer = Color(0xFF151B4A)
val LightTertiary = Color(0xFFB86E00)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFFDDB3)
val LightOnTertiaryContainer = Color(0xFF2C1700)
val LightError = Color(0xFFC62828)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)

/** "Live right now": hosting, connected, a host answering discovery. Readable on both schemes. */
val Live = Color(0xFF59D978)
