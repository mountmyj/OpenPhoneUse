package com.phoneuse.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.phoneuse.app.ThemeMode

/** Design tokens for the light and dark themes. */
@Immutable
data class PuColors(
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val line: Color,
    val lineSoft: Color,
    val inputBorder: Color,
    val text: Color,
    val textSub: Color,
    /** Secondary body text (step lines, card bodies). */
    val text2: Color,
    val bubble: Color,
    /** Fill of primary buttons, send/stop and switches: the text colour. */
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    /** Second stop of the AI gradient ([accent] is the first). */
    val accentEnd: Color,
    val accentText: Color,
    val accentSoft: Color,
    val accentBorder: Color,
    val danger: Color,
    val dangerSoft: Color,
    val dangerBorder: Color,
    val money: Color,
    val moneySoft: Color,
    val moneyBorder: Color,
    val secure: Color,
    val secureSoft: Color,
    val secureBorder: Color,
    val success: Color,
    /** Sunken boxes inside cards (file lists, quoted content). */
    val sunken: Color,
    val chip: Color,
    val segmentBg: Color,
    val segmentOn: Color,
    val switchOff: Color,
    val radioOff: Color,
    val scrim: Color,
    /** Ambient/spot colour for card shadows. */
    val shadow: Color,
    val glow: Color,
    val agentDot: Color,
    val liveBg: Color,
    val liveBorder: Color,
    val liveText: Color,
    /** Memory purple: used-memory chips, the "기억했어요" line. */
    val memory: Color,
    val memorySoft: Color,
    val memoryText: Color,
    /** Background of a memory the app is not sure about ("맞나요?"). */
    val guessBg: Color,
)

/** Apple iOS system palette (light). Alpha-free tokens so every existing screen inherits the new look. */
val LightPu = PuColors(
    dark = false,
    bg = Color(0xFFF2F2F7),
    surface = Color(0xFFFFFFFF),
    line = Color(0xFFE5E5EA),
    lineSoft = Color(0xFFEFEFF4),
    inputBorder = Color(0xFFC7C7CC),
    text = Color(0xFF000000),
    textSub = Color(0xFF636366),
    text2 = Color(0xFF3C3C43),
    bubble = Color(0xFFE9E9EB),
    primary = Color(0xFF007AFF),
    onPrimary = Color(0xFFFFFFFF),
    accent = Color(0xFF007AFF),
    accentEnd = Color(0xFF5AC8FA),
    accentText = Color(0xFF0062CC),
    accentSoft = Color(0xFFE8F2FF),
    accentBorder = Color(0xFFB8D8FF),
    danger = Color(0xFFFF3B30),
    dangerSoft = Color(0xFFFFECEB),
    dangerBorder = Color(0xFFFFC9C4),
    money = Color(0xFF007AFF),
    moneySoft = Color(0xFFE8F2FF),
    moneyBorder = Color(0xFFB8D8FF),
    secure = Color(0xFF1C1C1E),
    secureSoft = Color(0xFFF2F2F7),
    secureBorder = Color(0xFFE5E5EA),
    success = Color(0xFF34C759),
    sunken = Color(0xFFF2F2F7),
    chip = Color(0xFFF2F2F7),
    segmentBg = Color(0xFFE9E9EB),
    segmentOn = Color(0xFFFFFFFF),
    switchOff = Color(0xFFE9E9EB),
    radioOff = Color(0xFFC7C7CC),
    scrim = Color(0x66000000),
    shadow = Color(0x1A000000),
    glow = Color(0xFF007AFF),
    agentDot = Color(0xFF007AFF),
    liveBg = Color(0xFFE8F2FF),
    liveBorder = Color(0xFFB8D8FF),
    liveText = Color(0xFF0062CC),
    memory = Color(0xFF5856D6),
    memorySoft = Color(0xFFEEEDFB),
    memoryText = Color(0xFF3634A3),
    guessBg = Color(0xFFFFF8E1),
)

/** Apple iOS system palette (dark). */
val DarkPu = PuColors(
    dark = true,
    bg = Color(0xFF000000),
    surface = Color(0xFF1C1C1E),
    line = Color(0xFF38383A),
    lineSoft = Color(0xFF2C2C2E),
    inputBorder = Color(0xFF48484A),
    text = Color(0xFFFFFFFF),
    textSub = Color(0xFF98989F),
    text2 = Color(0xFFAEAEB2),
    bubble = Color(0xFF2C2C2E),
    primary = Color(0xFF0A84FF),
    onPrimary = Color(0xFFFFFFFF),
    accent = Color(0xFF0A84FF),
    accentEnd = Color(0xFF64D2FF),
    accentText = Color(0xFF64D2FF),
    accentSoft = Color(0xFF0F2A47),
    accentBorder = Color(0xFF1C4B7A),
    danger = Color(0xFFFF453A),
    dangerSoft = Color(0xFF3A1512),
    dangerBorder = Color(0xFF5C221C),
    money = Color(0xFF64D2FF),
    moneySoft = Color(0xFF0E2A3D),
    moneyBorder = Color(0xFF1E4A66),
    secure = Color(0xFFFFFFFF),
    secureSoft = Color(0xFF1C1C1E),
    secureBorder = Color(0xFF38383A),
    success = Color(0xFF30D158),
    sunken = Color(0xFF2C2C2E),
    chip = Color(0xFF2C2C2E),
    segmentBg = Color(0xFF2C2C2E),
    segmentOn = Color(0xFF636366),
    switchOff = Color(0xFF39393D),
    radioOff = Color(0xFF5C5C60),
    scrim = Color(0x8C000000),
    shadow = Color(0x80000000),
    glow = Color(0xFF0A84FF),
    agentDot = Color(0xFF0A84FF),
    liveBg = Color(0xFF102A43),
    liveBorder = Color(0xFF1F4B73),
    liveText = Color(0xFF64D2FF),
    memory = Color(0xFF5E5CE6),
    memorySoft = Color(0xFF232346),
    memoryText = Color(0xFFA5A4FF),
    guessBg = Color(0xFF2C2317),
)

val LocalPu = staticCompositionLocalOf { LightPu }

/** Shorthand for the current palette. */
val pu: PuColors
    @Composable get() = LocalPu.current

/**
 * Bundled Noto Sans SC (variable weight, OFL): a clean Apple-like sans for Latin and CJK that ignores a
 * handwritten system font chosen in the phone's theme.
 */
val PlexSans: FontFamily = listOf(
    FontWeight.Light to 300,
    FontWeight.Normal to 400,
    FontWeight.Medium to 500,
    FontWeight.SemiBold to 600,
    FontWeight.Bold to 700,
    FontWeight.ExtraBold to 800,
).map { (weight, axis) ->
    androidx.compose.ui.text.font.Font(
        resId = com.phoneuse.R.font.noto_sans_sc,
        weight = weight,
        variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(
            androidx.compose.ui.text.font.FontVariation.weight(axis),
        ),
    )
}.let { FontFamily(it) }


/** Tabular-figure numbers for times, distances and counts (same clean sans, never the vendor's handwriting font). */
val PlexMono = PlexSans

/** Tabular figures, as the boards' `.mono` class. */
val MonoStyle = TextStyle(fontFamily = PlexMono, fontFeatureSettings = "tnum")

private val BaseText = TextStyle(fontFamily = PlexSans, fontSize = 15.sp, lineHeight = 22.sp)

private val PuTypography = Typography().let { t ->
    Typography(
        displayLarge = t.displayLarge.copy(fontFamily = PlexSans),
        displayMedium = t.displayMedium.copy(fontFamily = PlexSans),
        displaySmall = t.displaySmall.copy(fontFamily = PlexSans),
        headlineLarge = t.headlineLarge.copy(fontFamily = PlexSans),
        headlineMedium = t.headlineMedium.copy(fontFamily = PlexSans),
        headlineSmall = t.headlineSmall.copy(fontFamily = PlexSans),
        titleLarge = t.titleLarge.copy(fontFamily = PlexSans),
        titleMedium = t.titleMedium.copy(fontFamily = PlexSans),
        titleSmall = t.titleSmall.copy(fontFamily = PlexSans),
        bodyLarge = BaseText,
        bodyMedium = BaseText,
        bodySmall = t.bodySmall.copy(fontFamily = PlexSans),
        labelLarge = t.labelLarge.copy(fontFamily = PlexSans),
        labelMedium = t.labelMedium.copy(fontFamily = PlexSans),
        labelSmall = t.labelSmall.copy(fontFamily = PlexSans),
    )
}

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** [fontScale]: Settings "글자 크기", on top of the system font size. */
@Composable
fun PhoneUseTheme(dark: Boolean, fontScale: Float = 1f, content: @Composable () -> Unit) {
    val c = if (dark) DarkPu else LightPu
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.primary, onPrimary = c.onPrimary, background = c.bg, onBackground = c.text,
            surface = c.surface, onSurface = c.text, onSurfaceVariant = c.textSub, outline = c.inputBorder,
            outlineVariant = c.line, error = c.danger, surfaceContainerLow = c.surface, surfaceContainer = c.surface,
            surfaceContainerHigh = c.surface, surfaceContainerHighest = c.surface, scrim = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = c.primary, onPrimary = c.onPrimary, background = c.bg, onBackground = c.text,
            surface = c.surface, onSurface = c.text, onSurfaceVariant = c.textSub, outline = c.inputBorder,
            outlineVariant = c.line, error = c.danger, surfaceContainerLow = c.surface, surfaceContainer = c.surface,
            surfaceContainerHigh = c.surface, surfaceContainerHighest = c.surface, scrim = Color.Black,
        )
    }
    val selection = TextSelectionColors(handleColor = c.accent, backgroundColor = c.accent.copy(alpha = 0.3f))
    MaterialTheme(colorScheme = scheme, typography = PuTypography) {
        CompositionLocalProvider(
            LocalPu provides c,
            androidx.compose.foundation.text.selection.LocalTextSelectionColors provides selection,
        ) {
            if (fontScale == 1f) {
                content()
            } else {
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale * fontScale), content = content)
            }
        }
    }
}
