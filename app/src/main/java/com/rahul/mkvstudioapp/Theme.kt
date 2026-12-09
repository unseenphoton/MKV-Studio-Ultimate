package com.rahul.mkvstudioapp

import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
    EMERALD("Emerald", 158f),
    AMBER("Amber", 34f),
    CORAL("Coral", 352f),
    VIOLET("Violet", 262f),
    TEAL("Teal", 184f),
    ROSE("Rose", 336f),
    INDIGO("Indigo", 236f),
    CYAN("Cyan", 196f),
    LIME("Lime", 88f),
    TERRACOTTA("Terracotta", 18f),
    CUSTOM("Custom", 214f, isCustom = true)
}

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
    val dynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
)

object ThemePrefs {
    private const val PREFS_NAME = "mkv_studio_appearance_prefs"
    private const val KEY_MODE = "theme_mode"
    private const val KEY_ACCENT = "theme_accent"
    private const val KEY_CUSTOM_HUE = "theme_custom_hue"
    private const val KEY_DYNAMIC = "theme_dynamic_color"

    fun load(context: Context): ThemeSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val defaultDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        val modeName = prefs.getString(KEY_MODE, AppThemeMode.SYSTEM.name)
        val mode = AppThemeMode.entries.firstOrNull { it.name == modeName } ?: AppThemeMode.SYSTEM

        val accentName = prefs.getString(KEY_ACCENT, AppAccent.STUDIO_BLUE.name)
        val accent = AppAccent.entries.firstOrNull { it.name == accentName } ?: AppAccent.STUDIO_BLUE

        val customHue = prefs.getFloat(KEY_CUSTOM_HUE, 214f).coerceIn(0f, 360f)
        val dynamic = prefs.getBoolean(KEY_DYNAMIC, defaultDynamic)

        return ThemeSettings(
            mode = mode,
            accent = accent,
            customHue = customHue,
            dynamicColor = dynamic
        )
    }

    fun save(context: Context, settings: ThemeSettings) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODE, settings.mode.name)
            .putString(KEY_ACCENT, settings.accent.name)
            .putFloat(KEY_CUSTOM_HUE, settings.customHue.coerceIn(0f, 360f))
            .putBoolean(KEY_DYNAMIC, settings.dynamicColor)
            .apply()
    }
}

fun isDarkThemeActive(mode: AppThemeMode, systemDark: Boolean): Boolean = when (mode) {
    AppThemeMode.SYSTEM -> systemDark
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK, AppThemeMode.AMOLED -> true
}

private fun buildTonalAccentScheme(hue: Float, dark: Boolean): ColorScheme {
    val h = ((hue % 360f) + 360f) % 360f
    val secondaryHue = (h + 24f) % 360f
    val tertiaryHue = (h + 62f) % 360f

    return if (dark) {
        darkColorScheme(
            primary = Color.hsv(h, 0.42f, 0.96f),
            onPrimary = Color.hsv(h, 0.85f, 0.24f),
            primaryContainer = Color.hsv(h, 0.72f, 0.36f),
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
            primary = Color.hsv(h, 0.82f, 0.64f),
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
    val accentScheme = buildTonalAccentScheme(activeHue, isDark)
    val context = LocalContext.current

    val coloredScheme = if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        accentScheme
    }

    val finalScheme = if (settings.mode == AppThemeMode.AMOLED) {
        coloredScheme.copy(
            background = Color(0xFF000000),
            surface = Color(0xFF000000),
            surfaceContainerLowest = Color(0xFF000000),
            surfaceContainerLow = Color(0xFF0C0C0E),
            surfaceContainer = Color(0xFF141418),
            surfaceContainerHigh = Color(0xFF1C1C22),
            surfaceContainerHighest = Color(0xFF25252D)
        )
    } else {
        coloredScheme
    }

    MaterialTheme(
        colorScheme = finalScheme,
        typography = Typography(),
        shapes = ExpressiveShapes,
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    ElevatedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        content()
    }
}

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
                        Text(
                            text = mode.label,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium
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
                        onSettingsChange(settings.copy(dynamicColor = !settings.dynamicColor))
                    },
                    label = {
                        Text(
                            text = "Dynamic",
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
            }
        }

        if (!isDynamicActive) {
            Text(
                text = "Accent Color",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(AppAccent.entries, key = { it.name }) { accentItem ->
                    val swatchColor = if (accentItem.isCustom) {
                        Color.hsv(settings.customHue, 0.78f, 0.82f)
                    } else {
                        Color.hsv(accentItem.hue, 0.78f, 0.82f)
                    }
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
                        thumbColor = Color.hsv(customHue, 0.82f, 0.85f),
                        activeTrackColor = Color.hsv(customHue, 0.78f, 0.82f)
                    )
                )
            }
        }
    }
}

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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Appearance & Colors",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            ThemeAppearanceSelector(
                settings = settings,
                onSettingsChange = onSettingsChange
            )
        }
    }
}
