package com.fengdoudou.ledger.ui.theme

import android.app.Activity
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import com.fengdoudou.ledger.data.AppearanceMode
import com.fengdoudou.ledger.data.LedgerSkin

data class LedgerPalette(
    val sharkGreen: Color,
    val onGreen: Color,
    val sharkGreenDark: Color,
    val iosGreen: Color,
    val iosGreenSoft: Color,
    val ink: Color,
    val softBg: Color,
    val cardWhite: Color,
    val expenseRed: Color,
    val incomeGreen: Color,
    val muteGray: Color,
    val lineGray: Color,
    val iosFill: Color,
    val dayBar: Color,
    val onAccent: Color,
    val isDark: Boolean,
)

val LocalLedgerPalette = staticCompositionLocalOf { LedgerSkin.MINT.palette(dark = false) }

val LocalHideAmounts = staticCompositionLocalOf { false }

val SharkGreen: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.sharkGreen

val OnGreen: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.onGreen

val SharkGreenDark: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.sharkGreenDark

val IosGreen: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.iosGreen

val IosGreenSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.iosGreenSoft

val BeanGreen: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.sharkGreen

val BeanGreenDeep: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.sharkGreenDark

val BeanMint: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.sharkGreen

val Ink: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.ink

val SoftBg: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.softBg

val CardWhite: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.cardWhite

val ExpenseRed: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.expenseRed

val IncomeGreen: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.incomeGreen

val MuteGray: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.muteGray

val LineGray: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.lineGray

val IosFill: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.iosFill

val DayBar: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalLedgerPalette.current.dayBar

fun LedgerSkin.swatch(): Color = when (this) {
    LedgerSkin.MINT -> Color(0xFF8FD9B0)
    LedgerSkin.TEAL -> Color(0xFF5EC4B6)
    LedgerSkin.OCEAN -> Color(0xFF7EB8D4)
    LedgerSkin.MATCHA -> Color(0xFFC5D89A)
    LedgerSkin.LAVENDER -> Color(0xFFC4B5E0)
    LedgerSkin.PEACH -> Color(0xFFF5B7B1)
    LedgerSkin.SUNSET -> Color(0xFFF5B97A)
    LedgerSkin.ROSE -> Color(0xFFE8A0B8)
}

fun LedgerSkin.palette(dark: Boolean): LedgerPalette = when (this) {
    LedgerSkin.MINT -> if (dark) MintDark else MintLight
    LedgerSkin.TEAL -> if (dark) TealDark else TealLight
    LedgerSkin.OCEAN -> if (dark) OceanDark else OceanLight
    LedgerSkin.MATCHA -> if (dark) MatchaDark else MatchaLight
    LedgerSkin.LAVENDER -> if (dark) LavenderDark else LavenderLight
    LedgerSkin.PEACH -> if (dark) PeachDark else PeachLight
    LedgerSkin.SUNSET -> if (dark) SunsetDark else SunsetLight
    LedgerSkin.ROSE -> if (dark) RoseDark else RoseLight
}

fun resolvePalette(
    skin: LedgerSkin,
    appearance: AppearanceMode,
    systemDark: Boolean,
): LedgerPalette {
    val dark = when (appearance) {
        AppearanceMode.FOLLOW_SYSTEM -> systemDark
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
    }
    return skin.palette(dark)
}

private val MintLight = LedgerPalette(
    sharkGreen = Color(0xFF8FD9B0),
    onGreen = Color(0xFF1C3D2F),
    sharkGreenDark = Color(0xFF2F8F68),
    iosGreen = Color(0xFF2F8F68),
    iosGreenSoft = Color(0xFFE7F7EE),
    ink = Color(0xFF191919),
    softBg = Color(0xFFF2F8F4),
    cardWhite = Color(0xFFFFFFFF),
    expenseRed = Color(0xFFE24B4B),
    incomeGreen = Color(0xFF2F8F68),
    muteGray = Color(0xFF808080),
    lineGray = Color(0xFFE5E5E5),
    iosFill = Color(0xFFF7F7F7),
    dayBar = Color(0xFFE8F2EB),
    onAccent = Color.White,
    isDark = false,
)

private val MintDark = LedgerPalette(
    sharkGreen = Color(0xFF3E7A5C),
    onGreen = Color(0xFFE8F8F0),
    sharkGreenDark = Color(0xFF7ED9A8),
    iosGreen = Color(0xFF7ED9A8),
    iosGreenSoft = Color(0xFF24352C),
    ink = Color(0xFFF0F2F0),
    softBg = Color(0xFF121512),
    cardWhite = Color(0xFF1C211E),
    expenseRed = Color(0xFFF07171),
    incomeGreen = Color(0xFF7ED9A8),
    muteGray = Color(0xFF9AA19C),
    lineGray = Color(0xFF2C322E),
    iosFill = Color(0xFF262B28),
    dayBar = Color(0xFF1A1E1C),
    onAccent = Color(0xFF121512),
    isDark = true,
)

private val TealLight = LedgerPalette(
    sharkGreen = Color(0xFF5EC4B6),
    onGreen = Color(0xFF12352F),
    sharkGreenDark = Color(0xFF1F8A7A),
    iosGreen = Color(0xFF1F8A7A),
    iosGreenSoft = Color(0xFFE4F6F3),
    ink = Color(0xFF191919),
    softBg = Color(0xFFF1F8F7),
    cardWhite = Color(0xFFFFFFFF),
    expenseRed = Color(0xFFE24B4B),
    incomeGreen = Color(0xFF1F8A7A),
    muteGray = Color(0xFF808080),
    lineGray = Color(0xFFE5E5E5),
    iosFill = Color(0xFFF7F7F7),
    dayBar = Color(0xFFE4F2F0),
    onAccent = Color.White,
    isDark = false,
)

private val TealDark = LedgerPalette(
    sharkGreen = Color(0xFF2F6B62),
    onGreen = Color(0xFFE6F7F4),
    sharkGreenDark = Color(0xFF6ED4C6),
    iosGreen = Color(0xFF6ED4C6),
    iosGreenSoft = Color(0xFF1E3330),
    ink = Color(0xFFF0F4F3),
    softBg = Color(0xFF101413),
    cardWhite = Color(0xFF1A211F),
    expenseRed = Color(0xFFF07171),
    incomeGreen = Color(0xFF6ED4C6),
    muteGray = Color(0xFF96A19E),
    lineGray = Color(0xFF2A3331),
    iosFill = Color(0xFF242C2A),
    dayBar = Color(0xFF171D1C),
    onAccent = Color(0xFF101413),
    isDark = true,
)

private val OceanLight = LedgerPalette(
    sharkGreen = Color(0xFF7EB8D4),
    onGreen = Color(0xFF163044),
    sharkGreenDark = Color(0xFF3A7CA5),
    iosGreen = Color(0xFF3A7CA5),
    iosGreenSoft = Color(0xFFE6F2F8),
    ink = Color(0xFF191919),
    softBg = Color(0xFFF2F6F9),
    cardWhite = Color(0xFFFFFFFF),
    expenseRed = Color(0xFFE24B4B),
    incomeGreen = Color(0xFF3A7CA5),
    muteGray = Color(0xFF808080),
    lineGray = Color(0xFFE5E5E5),
    iosFill = Color(0xFFF7F7F7),
    dayBar = Color(0xFFE6EEF3),
    onAccent = Color.White,
    isDark = false,
)

private val OceanDark = LedgerPalette(
    sharkGreen = Color(0xFF3A5F78),
    onGreen = Color(0xFFE8F3F8),
    sharkGreenDark = Color(0xFF8EC4DE),
    iosGreen = Color(0xFF8EC4DE),
    iosGreenSoft = Color(0xFF22303A),
    ink = Color(0xFFEEF3F6),
    softBg = Color(0xFF101418),
    cardWhite = Color(0xFF1A2026),
    expenseRed = Color(0xFFF07171),
    incomeGreen = Color(0xFF8EC4DE),
    muteGray = Color(0xFF96A0A8),
    lineGray = Color(0xFF2A333A),
    iosFill = Color(0xFF242B32),
    dayBar = Color(0xFF161B20),
    onAccent = Color(0xFF101418),
    isDark = true,
)

private val MatchaLight = LedgerPalette(
    sharkGreen = Color(0xFFC5D89A),
    onGreen = Color(0xFF2A3A14),
    sharkGreenDark = Color(0xFF6B8F3A),
    iosGreen = Color(0xFF6B8F3A),
    iosGreenSoft = Color(0xFFF1F6E6),
    ink = Color(0xFF191919),
    softBg = Color(0xFFF6F8F0),
    cardWhite = Color(0xFFFFFFFF),
    expenseRed = Color(0xFFE24B4B),
    incomeGreen = Color(0xFF6B8F3A),
    muteGray = Color(0xFF808080),
    lineGray = Color(0xFFE5E5E5),
    iosFill = Color(0xFFF7F7F7),
    dayBar = Color(0xFFEEF3E4),
    onAccent = Color.White,
    isDark = false,
)

private val MatchaDark = LedgerPalette(
    sharkGreen = Color(0xFF4F6A2E),
    onGreen = Color(0xFFEFF6DE),
    sharkGreenDark = Color(0xFFB5D07A),
    iosGreen = Color(0xFFB5D07A),
    iosGreenSoft = Color(0xFF2A3320),
    ink = Color(0xFFF2F4EE),
    softBg = Color(0xFF131510),
    cardWhite = Color(0xFF1C2118),
    expenseRed = Color(0xFFF07171),
    incomeGreen = Color(0xFFB5D07A),
    muteGray = Color(0xFF9AA194),
    lineGray = Color(0xFF2E3328),
    iosFill = Color(0xFF262B22),
    dayBar = Color(0xFF181C14),
    onAccent = Color(0xFF131510),
    isDark = true,
)

private val LavenderLight = LedgerPalette(
    sharkGreen = Color(0xFFC4B5E0),
    onGreen = Color(0xFF2C2044),
    sharkGreenDark = Color(0xFF6B5B95),
    iosGreen = Color(0xFF6B5B95),
    iosGreenSoft = Color(0xFFF3EEF8),
    ink = Color(0xFF191919),
    softBg = Color(0xFFF6F3F9),
    cardWhite = Color(0xFFFFFFFF),
    expenseRed = Color(0xFFE24B4B),
    incomeGreen = Color(0xFF6B5B95),
    muteGray = Color(0xFF808080),
    lineGray = Color(0xFFE5E5E5),
    iosFill = Color(0xFFF7F7F7),
    dayBar = Color(0xFFEEEAF4),
    onAccent = Color.White,
    isDark = false,
)

private val LavenderDark = LedgerPalette(
    sharkGreen = Color(0xFF5A4A78),
    onGreen = Color(0xFFF3EEF8),
    sharkGreenDark = Color(0xFFC4B5E0),
    iosGreen = Color(0xFFC4B5E0),
    iosGreenSoft = Color(0xFF2C2638),
    ink = Color(0xFFF2F0F6),
    softBg = Color(0xFF141218),
    cardWhite = Color(0xFF1E1B24),
    expenseRed = Color(0xFFF07171),
    incomeGreen = Color(0xFFC4B5E0),
    muteGray = Color(0xFF9A96A4),
    lineGray = Color(0xFF322E3A),
    iosFill = Color(0xFF28242E),
    dayBar = Color(0xFF1A1720),
    onAccent = Color(0xFF141218),
    isDark = true,
)

private val PeachLight = LedgerPalette(
    sharkGreen = Color(0xFFF5B7B1),
    onGreen = Color(0xFF4A2220),
    sharkGreenDark = Color(0xFFC45C5C),
    iosGreen = Color(0xFFC45C5C),
    iosGreenSoft = Color(0xFFFBEDED),
    ink = Color(0xFF191919),
    softBg = Color(0xFFF9F3F2),
    cardWhite = Color(0xFFFFFFFF),
    expenseRed = Color(0xFFE24B4B),
    incomeGreen = Color(0xFFC45C5C),
    muteGray = Color(0xFF808080),
    lineGray = Color(0xFFE5E5E5),
    iosFill = Color(0xFFF7F7F7),
    dayBar = Color(0xFFF5EBEA),
    onAccent = Color.White,
    isDark = false,
)

private val PeachDark = LedgerPalette(
    sharkGreen = Color(0xFF7A3E3C),
    onGreen = Color(0xFFFBEDED),
    sharkGreenDark = Color(0xFFF0A8A2),
    iosGreen = Color(0xFFF0A8A2),
    iosGreenSoft = Color(0xFF3A2626),
    ink = Color(0xFFF6F0F0),
    softBg = Color(0xFF161212),
    cardWhite = Color(0xFF221C1C),
    expenseRed = Color(0xFFF07171),
    incomeGreen = Color(0xFFF0A8A2),
    muteGray = Color(0xFFA39898),
    lineGray = Color(0xFF3A3030),
    iosFill = Color(0xFF2C2626),
    dayBar = Color(0xFF1C1717),
    onAccent = Color(0xFF161212),
    isDark = true,
)

private val SunsetLight = LedgerPalette(
    sharkGreen = Color(0xFFF5B97A),
    onGreen = Color(0xFF4A2E10),
    sharkGreenDark = Color(0xFFC47A2F),
    iosGreen = Color(0xFFC47A2F),
    iosGreenSoft = Color(0xFFFBF1E4),
    ink = Color(0xFF191919),
    softBg = Color(0xFFF8F4EE),
    cardWhite = Color(0xFFFFFFFF),
    expenseRed = Color(0xFFE24B4B),
    incomeGreen = Color(0xFFC47A2F),
    muteGray = Color(0xFF808080),
    lineGray = Color(0xFFE5E5E5),
    iosFill = Color(0xFFF7F7F7),
    dayBar = Color(0xFFF4EBDD),
    onAccent = Color.White,
    isDark = false,
)

private val SunsetDark = LedgerPalette(
    sharkGreen = Color(0xFF7A4E22),
    onGreen = Color(0xFFFBF1E4),
    sharkGreenDark = Color(0xFFF0B56A),
    iosGreen = Color(0xFFF0B56A),
    iosGreenSoft = Color(0xFF3A2C1C),
    ink = Color(0xFFF6F2EC),
    softBg = Color(0xFF161310),
    cardWhite = Color(0xFF221C16),
    expenseRed = Color(0xFFF07171),
    incomeGreen = Color(0xFFF0B56A),
    muteGray = Color(0xFFA39A90),
    lineGray = Color(0xFF3A3228),
    iosFill = Color(0xFF2C2720),
    dayBar = Color(0xFF1C1814),
    onAccent = Color(0xFF161310),
    isDark = true,
)

private val RoseLight = LedgerPalette(
    sharkGreen = Color(0xFFE8A0B8),
    onGreen = Color(0xFF4A2030),
    sharkGreenDark = Color(0xFFB85A7A),
    iosGreen = Color(0xFFB85A7A),
    iosGreenSoft = Color(0xFFF8EAF0),
    ink = Color(0xFF191919),
    softBg = Color(0xFFF8F2F5),
    cardWhite = Color(0xFFFFFFFF),
    expenseRed = Color(0xFFE24B4B),
    incomeGreen = Color(0xFFB85A7A),
    muteGray = Color(0xFF808080),
    lineGray = Color(0xFFE5E5E5),
    iosFill = Color(0xFFF7F7F7),
    dayBar = Color(0xFFF3E6EC),
    onAccent = Color.White,
    isDark = false,
)

private val RoseDark = LedgerPalette(
    sharkGreen = Color(0xFF7A3A50),
    onGreen = Color(0xFFF8EAF0),
    sharkGreenDark = Color(0xFFE8A0B8),
    iosGreen = Color(0xFFE8A0B8),
    iosGreenSoft = Color(0xFF3A2430),
    ink = Color(0xFFF6F0F3),
    softBg = Color(0xFF161214),
    cardWhite = Color(0xFF221C1F),
    expenseRed = Color(0xFFF07171),
    incomeGreen = Color(0xFFE8A0B8),
    muteGray = Color(0xFFA3969C),
    lineGray = Color(0xFF3A3034),
    iosFill = Color(0xFF2C2628),
    dayBar = Color(0xFF1C1719),
    onAccent = Color(0xFF161214),
    isDark = true,
)

@Composable
fun LedgerTheme(
    skin: LedgerSkin = LedgerSkin.MINT,
    appearance: AppearanceMode = AppearanceMode.FOLLOW_SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val palette = resolvePalette(skin, appearance, systemDark)
    val view = LocalView.current
    SideEffect {
        val activity = view.context as? Activity ?: return@SideEffect
        val dark = palette.isDark
        (activity as? ComponentActivity)?.enableEdgeToEdge(
            statusBarStyle = if (dark) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT,
                )
            },
            navigationBarStyle = if (dark) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT,
                )
            },
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            activity.window.isNavigationBarContrastEnforced = false
        }
    }
    val scheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.sharkGreen,
            onPrimary = palette.onGreen,
            secondary = palette.sharkGreenDark,
            onSecondary = palette.onAccent,
            background = palette.softBg,
            surface = palette.cardWhite,
            surfaceContainerLowest = palette.cardWhite,
            surfaceContainerLow = palette.cardWhite,
            surfaceContainer = palette.cardWhite,
            surfaceContainerHigh = palette.cardWhite,
            surfaceContainerHighest = palette.iosFill,
            onBackground = palette.ink,
            onSurface = palette.ink,
            onSurfaceVariant = palette.muteGray,
            error = palette.expenseRed,
            onError = Color.White,
            outline = palette.lineGray,
        )
    } else {
        lightColorScheme(
            primary = palette.sharkGreen,
            onPrimary = palette.onGreen,
            secondary = palette.sharkGreenDark,
            onSecondary = Color.White,
            background = palette.softBg,
            surface = palette.cardWhite,
            surfaceContainerLowest = palette.cardWhite,
            surfaceContainerLow = palette.cardWhite,
            surfaceContainer = palette.cardWhite,
            surfaceContainerHigh = palette.cardWhite,
            surfaceContainerHighest = palette.iosFill,
            onBackground = palette.ink,
            onSurface = palette.ink,
            onSurfaceVariant = palette.muteGray,
            error = palette.expenseRed,
            onError = Color.White,
            outline = palette.lineGray,
        )
    }
    CompositionLocalProvider(LocalLedgerPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            content = content,
        )
    }
}
