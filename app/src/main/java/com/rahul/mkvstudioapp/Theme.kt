package com.rahul.mkvstudioapp

import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED")
}

enum class AppAccent(val label: String, val hue: Float, val isCustom: Boolean = false) {
    STUDIO_BLUE("Blue", 214f),
    ROYAL("Royal", 226f),
    INDIGO("Indigo", 236f),
    VIOLET("Violet", 262f),
    PURPLE("Purple", 282f),
    MAGENTA("Magenta", 308f),
    ROSE("Rose", 336f),
    CORAL("Coral", 352f),
    CRIMSON("Crimson", 4f),
    TERRACOTTA("Terracotta", 16f),
    AMBER("Amber", 34f),
    GOLD("Gold", 46f),
    LIME("Lime", 88f),
    EMERALD("Emerald", 158f),
    MINT("Mint", 170f),
    TEAL("Teal", 184f),
    CYAN("Cyan", 196f),
    SKY("Sky", 205f),
    ARCTIC("Arctic", 192f),
    SLATE("Slate", 210f),
    GRAPHITE("Graphite", 220f),
    SAND("Sand", 42f),
    COFFEE("Coffee", 24f),
    JADE("Jade", 146f),
    OCEAN("Ocean", 200f),
    LAVENDER("Lavender", 254f),
    SUNSET("Sunset", 12f),
    NEON_MINT("Neon Mint", 164f),
    CUSTOM("Custom", 214f, isCustom = true)
}

fun accentSwatchColor(accent: AppAccent, customHue: Float, customSaturation: Float, customValue: Float): Color =
    if (accent.isCustom) Color.hsv(customHue, customSaturation, customValue)
    else Color.hsv(accent.hue, 0.78f, 0.82f)

fun accentDisplayName(settings: ThemeSettings): String =
    if (settings.accent.isCustom) "Custom ${settings.customHue.toInt()}°" else settings.accent.label

val MonospaceCodeStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 12.sp,
    lineHeight = 16.sp
)

val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

data class ThemeSettings(
    val mode: AppThemeMode = AppThemeMode.SYSTEM,
    val accent: AppAccent = AppAccent.STUDIO_BLUE,
    val customHue: Float = 214f,
    val customSaturation: Float = 0.78f,
    val customValue: Float = 0.86f,
    val dynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    // Opt-in modern glass surfaces (default OFF = current look preserved).
    val glassStyle: Boolean = false
)

object ThemePrefs {
    private const val PREFS_NAME = "mkv_studio_appearance_prefs"
    private const val KEY_MODE = "theme_mode"
    private const val KEY_ACCENT = "theme_accent"
    private const val KEY_CUSTOM_HUE = "theme_custom_hue"
    private const val KEY_CUSTOM_SAT = "theme_custom_saturation"
    private const val KEY_CUSTOM_VAL = "theme_custom_value"
    private const val KEY_DYNAMIC = "theme_dynamic_color"
    private const val KEY_GLASS = "theme_glass_style"

    fun load(context: Context): ThemeSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val defaultDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        val modeName = prefs.getString(KEY_MODE, AppThemeMode.SYSTEM.name)
        val mode = AppThemeMode.entries.firstOrNull { it.name == modeName } ?: AppThemeMode.SYSTEM

        val accentName = prefs.getString(KEY_ACCENT, AppAccent.STUDIO_BLUE.name)
        val accent = AppAccent.entries.firstOrNull { it.name == accentName } ?: AppAccent.STUDIO_BLUE

        val customHue = prefs.getFloat(KEY_CUSTOM_HUE, 214f).coerceIn(0f, 360f)
        val customSaturation = prefs.getFloat(KEY_CUSTOM_SAT, 0.78f).coerceIn(0f, 1f)
        val customValue = prefs.getFloat(KEY_CUSTOM_VAL, 0.86f).coerceIn(0.05f, 1f)
        val dynamic = prefs.getBoolean(KEY_DYNAMIC, defaultDynamic)
        val glass = prefs.getBoolean(KEY_GLASS, false)

        return ThemeSettings(
            mode = mode,
            accent = accent,
            customHue = customHue,
            customSaturation = customSaturation,
            customValue = customValue,
            dynamicColor = dynamic,
            glassStyle = glass
        )
    }

    fun save(context: Context, settings: ThemeSettings) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODE, settings.mode.name)
            .putString(KEY_ACCENT, settings.accent.name)
            .putFloat(KEY_CUSTOM_HUE, settings.customHue.coerceIn(0f, 360f))
            .putFloat(KEY_CUSTOM_SAT, settings.customSaturation.coerceIn(0f, 1f))
            .putFloat(KEY_CUSTOM_VAL, settings.customValue.coerceIn(0.05f, 1f))
            .putBoolean(KEY_DYNAMIC, settings.dynamicColor)
            .putBoolean(KEY_GLASS, settings.glassStyle)
            .apply()
    }
}

fun isDarkThemeActive(mode: AppThemeMode, systemDark: Boolean): Boolean = when (mode) {
    AppThemeMode.SYSTEM -> systemDark
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK, AppThemeMode.AMOLED -> true
}

private fun buildTonalAccentScheme(
    hue: Float,
    dark: Boolean,
    saturation: Float = 0.78f,
    value: Float = 0.86f
): ColorScheme {
    val sat = saturation.coerceIn(0.12f, 1f)
    val h = ((hue % 360f) + 360f) % 360f
    val secondaryHue = (h + 24f) % 360f
    val tertiaryHue = (h + 62f) % 360f

    return if (dark) {
        darkColorScheme(
            primary = Color.hsv(h, sat.coerceAtMost(0.62f), value.coerceIn(0.72f, 0.97f)),
            onPrimary = Color.hsv(h, 0.85f, if (dark) 0.24f else 0.24f),
            primaryContainer = Color.hsv(h, sat.coerceIn(0.30f, 0.85f), 0.36f),
            onPrimaryContainer = Color.hsv(h, 0.22f, 0.98f),
            secondary = Color.hsv(secondaryHue, 0.26f, 0.86f),
            onSecondary = Color.hsv(secondaryHue, 0.65f, 0.22f),
            secondaryContainer = Color.hsv(secondaryHue, 0.45f, 0.32f),
            onSecondaryContainer = Color.hsv(secondaryHue, 0.18f, 0.94f),
            tertiary = Color.hsv(tertiaryHue, 0.34f, 0.88f),
            onTertiary = Color.hsv(tertiaryHue, 0.70f, 0.22f),
            tertiaryContainer = Color.hsv(tertiaryHue, 0.50f, 0.33f),
            onTertiaryContainer = Color.hsv(tertiaryHue, 0.18f, 0.95f)
        )
    } else {
        lightColorScheme(
            primary = Color.hsv(h, sat.coerceIn(0.35f, 0.95f), value.coerceIn(0.45f, 0.80f)),
            onPrimary = Color.White,
            primaryContainer = Color.hsv(h, 0.22f, 0.97f),
            onPrimaryContainer = Color.hsv(h, 0.88f, 0.22f),
            secondary = Color.hsv(secondaryHue, 0.36f, 0.48f),
            onSecondary = Color.White,
            secondaryContainer = Color.hsv(secondaryHue, 0.18f, 0.93f),
            onSecondaryContainer = Color.hsv(secondaryHue, 0.65f, 0.20f),
            tertiary = Color.hsv(tertiaryHue, 0.42f, 0.48f),
            onTertiary = Color.White,
            tertiaryContainer = Color.hsv(tertiaryHue, 0.20f, 0.94f),
            onTertiaryContainer = Color.hsv(tertiaryHue, 0.68f, 0.20f)
        )
    }
}

@Composable
fun MkvStudioTheme(
    settings: ThemeSettings,
    content: @Composable () -> Unit
) {
    val isDark = isDarkThemeActive(settings.mode, isSystemInDarkTheme())
    val activeHue = if (settings.accent.isCustom) settings.customHue else settings.accent.hue
    val accentScheme = if (settings.accent.isCustom) {
        buildTonalAccentScheme(activeHue, isDark, settings.customSaturation, settings.customValue)
    } else {
        // Grayscale-leaning presets (slate/graphite) need gentler saturation
        // in the tonal scheme or they render as loud blue.
        val tonalSat = if (settings.accent in listOf(AppAccent.SLATE, AppAccent.GRAPHITE)) 0.35f else 0.78f
        buildTonalAccentScheme(activeHue, isDark, tonalSat, 0.86f)
    }
    val context = LocalContext.current

    val coloredScheme = if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        accentScheme
    }

    // AMOLED upgrades: pure-black screen surfaces (pixels fully off),
    // barely-lifted cards so elevation still reads on OLED, pure-black
    // scrim, and a brighter error so destructive actions stay legible.
    val finalScheme = if (settings.mode == AppThemeMode.AMOLED) {
        coloredScheme.copy(
            background = Color(0xFF000000),
            onBackground = Color.hsv(activeHue, 0.10f, 0.96f),
            surface = Color(0xFF000000),
            onSurface = Color.hsv(activeHue, 0.10f, 0.96f),
            surfaceVariant = Color(0xFF17171C),
            onSurfaceVariant = Color.hsv(activeHue, 0.14f, 0.80f),
            surfaceContainerLowest = Color(0xFF000000),
            surfaceContainerLow = Color(0xFF0A0A0C),
            surfaceContainer = Color(0xFF121216),
            surfaceContainerHigh = Color(0xFF1A1A1F),
            surfaceContainerHighest = Color(0xFF23232A),
            surfaceBright = Color(0xFF1A1A1F),
            surfaceDim = Color(0xFF000000),
            scrim = Color(0xFF000000),
            inverseSurface = Color.hsv(activeHue, 0.18f, 0.92f),
            inverseOnSurface = Color(0xFF101014),
            outline = Color.hsv(activeHue, 0.12f, 0.55f),
            outlineVariant = Color.hsv(activeHue, 0.12f, 0.32f),
            error = Color(0xFFFF6B6B),
            onError = Color(0xFF2A0000),
            errorContainer = Color(0xFF3A0D0D),
            onErrorContainer = Color(0xFFFFB3B3)
        )
    } else {
        coloredScheme
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalGlassStyle provides settings.glassStyle) {
        MaterialTheme(
            colorScheme = finalScheme,
            typography = premiumTypography(),
            shapes = ExpressiveShapes,
            content = content
        )
    }
}

val LocalGlassStyle = androidx.compose.runtime.staticCompositionLocalOf { false }

/** Max content width: phones full-width; tablets capped+centred at
 *  840dp in BOTH orientations (landscape keeps the same centred
 *  column -- zoomed-out density so more fits, per user request). */
@Composable
fun contentMaxWidth(): androidx.compose.ui.unit.Dp {
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    return if (cfg.screenWidthDp >= 720) 840.dp else Int.MAX_VALUE.dp
}

@Composable
fun isWideLayout(): Boolean {
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    return cfg.screenWidthDp >= 720
}

/** Short landscape (phones rotated / tablets short height): tighter
 *  list padding so more cards fit on screen at once. */
/** Compact phone portrait: narrow width OR short height.
 *  450dp covers common 360-412dp phones (1080px screens). */
@Composable
fun isCompactPhone(): Boolean {
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    return cfg.screenWidthDp < 450 ||
        (cfg.screenWidthDp < 600 && cfg.screenHeightDp < 700)
}

@Composable
fun isLandscapeShort(): Boolean {
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    return cfg.screenWidthDp > cfg.screenHeightDp && cfg.screenHeightDp < 500
}

/**
 * Long-press tooltip for icon buttons (Windows-hover equivalent on touch):
 * hold an icon ~450ms and a small label pops above it.
 * IMPORTANT: wrap the IconButton from OUTSIDE:
 *   AppTooltip("Delete") { IconButton(...) { Icon(...) } }
 * Implementation waits on pointer events WITHOUT consuming down/up, so
 * normal taps/clicks on the wrapped button keep working; only a hold
 * (no movement, >450ms) shows the label and consumes that press.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTooltip(label: String, content: @Composable () -> Unit) {
    var show by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier.pointerInput(label) {
            awaitPointerEventScope {
                while (true) {
                    val down = awaitPointerEvent().changes.firstOrNull {
                        it.changedToDown()
                    } ?: continue
                    val downTime = down.uptimeMillis
                    var longPressed = false
                    var released = false
                    while (!released) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed && change.previousPressed) {
                            released = true
                            if (longPressed) change.consume()
                        } else if (!longPressed &&
                            change.uptimeMillis - downTime > 450L
                        ) {
                            longPressed = true
                            show = true
                            change.consume()
                        }
                    }
                    if (longPressed) {
                        // consume() above prevents the click; hide soon.
                        show = true
                    }
                }
            }
        }
    ) {
        content()
        if (show) {
            LaunchedEffect(label) {
                kotlinx.coroutines.delay(1800L)
                show = false
            }
            val tooltipOffsetY = with(LocalDensity.current) { (-56).dp.roundToPx() }
            androidx.compose.ui.window.Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, tooltipOffsetY),
                onDismissRequest = { show = false },
                properties = androidx.compose.ui.window.PopupProperties(
                    focusable = false,
                    dismissOnBackPress = false,
                    dismissOnClickOutside = true
                )
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    tonalElevation = 4.dp
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

/** Premium type scale: slightly tighter display/headline, roomier body. */
fun premiumTypography(): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(letterSpacing = (-0.5).sp),
        displayMedium = base.displayMedium.copy(letterSpacing = (-0.5).sp),
        headlineLarge = base.headlineLarge.copy(letterSpacing = (-0.25).sp),
        headlineMedium = base.headlineMedium.copy(letterSpacing = (-0.25).sp),
        headlineSmall = base.headlineSmall.copy(letterSpacing = (-0.25).sp),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
        bodyLarge = base.bodyLarge.copy(lineHeight = 26.sp),
        bodyMedium = base.bodyMedium.copy(lineHeight = 22.sp),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold)
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isAmoled = scheme.background == Color(0xFF000000) &&
        scheme.surfaceContainerLowest == Color(0xFF000000)
    val glass = LocalGlassStyle.current
    val shape = MaterialTheme.shapes.large
    val borderModifier = if (isAmoled || glass) {
        modifier.border(
            width = if (glass) 1.dp else 1.dp,
            brush = if (glass) {
                Brush.linearGradient(
                    colors = listOf(
                        scheme.primary.copy(alpha = 0.42f),
                        scheme.outlineVariant.copy(alpha = 0.22f),
                        scheme.tertiary.copy(alpha = 0.30f)
                    )
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(scheme.outlineVariant, scheme.outlineVariant)
                )
            },
            shape = shape
        )
    } else {
        modifier
    }
    ElevatedCard(
        modifier = borderModifier,
        shape = shape,
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (glass) scheme.surfaceContainer.copy(alpha = 0.68f) else scheme.surfaceContainer,
            contentColor = scheme.onSurface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (isAmoled || glass) 0.dp else 2.dp)
    ) {
        if (glass) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.08f),
                                    scheme.primary.copy(alpha = 0.09f),
                                    Color.Transparent,
                                    scheme.tertiary.copy(alpha = 0.05f)
                                )
                            )
                        )
                )
                content()
            }
        } else {
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeAppearanceSelector(
    settings: ThemeSettings,
    onSettingsChange: (ThemeSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val isDynamicActive = supportsDynamic && settings.dynamicColor
    val isCustomActive = !isDynamicActive && settings.accent == AppAccent.CUSTOM

    val hueSpectrum = listOf(
        Color.hsv(0f, 0.80f, 0.90f),
        Color.hsv(60f, 0.80f, 0.90f),
        Color.hsv(120f, 0.80f, 0.90f),
        Color.hsv(180f, 0.80f, 0.90f),
        Color.hsv(240f, 0.80f, 0.90f),
        Color.hsv(300f, 0.80f, 0.90f),
        Color.hsv(360f, 0.80f, 0.90f)
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Theme Mode",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            AppThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = settings.mode == mode,
                    onClick = { onSettingsChange(settings.copy(mode = mode)) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = AppThemeMode.entries.size
                    ),
                    label = {
                        val narrow = isCompactPhone()
                        Text(
                            text = mode.label,
                            maxLines = 1,
                            softWrap = false,
                            style = if (narrow) {
                                MaterialTheme.typography.labelSmall
                            } else {
                                MaterialTheme.typography.labelMedium
                            }
                        )
                    }
                )
            }
        }

        if (supportsDynamic) {
            Text(
                text = "Color Source",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = settings.dynamicColor,
                    onClick = {
                        onSettingsChange(settings.copy(dynamicColor = true))
                    },
                    label = {
                        Text(
                            text = "Dynamic (Wallpaper)",
                            maxLines = 1,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
                FilterChip(
                    selected = !settings.dynamicColor,
                    onClick = {
                        onSettingsChange(settings.copy(dynamicColor = false))
                    },
                    label = {
                        Text(
                            text = "Accent Color",
                            maxLines = 1,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
            Text(
                text = if (settings.dynamicColor) {
                    "Colors follow your Android wallpaper. Turn off to use the accent presets below."
                } else {
                    "Fixed app colors. Pick a preset, or choose Custom for the full hue / saturation / brightness picker."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            text = "Surface Style",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !settings.glassStyle,
                onClick = { onSettingsChange(settings.copy(glassStyle = false)) },
                label = { Text("Classic", maxLines = 1) }
            )
            FilterChip(
                selected = settings.glassStyle,
                onClick = { onSettingsChange(settings.copy(glassStyle = true)) },
                label = { Text("Modern Glass", maxLines = 1) }
            )
        }
        Text(
            text = if (settings.glassStyle) {
                "Frosted translucent cards with a fine accent outline. Purely visual -- no behaviour change."
            } else {
                "Standard solid cards. Turn on Modern Glass for frosted translucent surfaces."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!isDynamicActive) {
            Text(
                text = "Accent Color Presets (${AppAccent.entries.size - 1} + Custom)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

val accentCols = if (isCompactPhone()) 3 else 4
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = accentCols
            ) {
                AppAccent.entries.forEach { accentItem ->
                    val swatchColor = accentSwatchColor(
                        accentItem,
                        settings.customHue,
                        settings.customSaturation,
                        settings.customValue
                    )
                    AccentPill(
                        label = accentItem.label,
                        swatch = swatchColor,
                        selected = settings.accent == accentItem,
                        isCustom = accentItem.isCustom,
                        onClick = {
                            onSettingsChange(settings.copy(accent = accentItem))
                        }
                    )
                }
            }
        }

        if (isCustomActive) {
            val customHue = settings.customHue.coerceIn(0f, 360f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Slider",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color.hsv(customHue, 0.80f, 0.85f))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        )
                        Text(
                            text = "${customHue.toInt()}°",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(hueSpectrum))
                )

                Slider(
                    value = customHue,
                    onValueChange = { newHue ->
                        onSettingsChange(
                            settings.copy(
                                accent = AppAccent.CUSTOM,
                                customHue = newHue
                            )
                        )
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.hsv(customHue, settings.customSaturation, settings.customValue),
                        activeTrackColor = Color.hsv(customHue, settings.customSaturation, settings.customValue)
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Saturation",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(settings.customSaturation * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.customSaturation,
                    onValueChange = { newSat ->
                        onSettingsChange(
                            settings.copy(
                                accent = AppAccent.CUSTOM,
                                customSaturation = newSat.coerceIn(0f, 1f)
                            )
                        )
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.hsv(customHue, newSatColor(settings), settings.customValue),
                        activeTrackColor = Color.hsv(customHue, newSatColor(settings), settings.customValue)
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Brightness",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(settings.customValue * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.customValue,
                    onValueChange = { newVal ->
                        onSettingsChange(
                            settings.copy(
                                accent = AppAccent.CUSTOM,
                                customValue = newVal.coerceIn(0.05f, 1f)
                            )
                        )
                    },
                    valueRange = 0.05f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.hsv(customHue, settings.customSaturation, 0.86f),
                        activeTrackColor = Color.hsv(customHue, settings.customSaturation, 0.86f)
                    )
                )
            }
        }
    }
}

private fun newSatColor(settings: ThemeSettings): Float = settings.customSaturation

@Composable
private fun AccentPill(
    label: String,
    swatch: Color,
    selected: Boolean,
    isCustom: Boolean,
    onClick: () -> Unit
) {
    val container = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(50),
        color = container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(swatch),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                } else if (isCustom) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = content
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeAppearanceBottomSheet(
    settings: ThemeSettings,
    onSettingsChange: (ThemeSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        // Scrollable so EVERY theme/accent/slider is reachable on small
        // or short screens (previously overflow was clipped off-screen).
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Appearance & Colors",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = when {
                    settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                        "Now: Dynamic wallpaper colors · ${settings.mode.label}"
                    settings.accent.isCustom ->
                        "Now: Custom ${settings.customHue.toInt()}° · ${settings.mode.label}${if (settings.glassStyle) " · Glass" else ""}"
                    else -> "Now: ${settings.accent.label} · ${settings.mode.label}${if (settings.glassStyle) " · Glass" else ""}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ThemeAppearanceSelector(
                settings = settings,
                onSettingsChange = onSettingsChange
            )
        }
    }
}
