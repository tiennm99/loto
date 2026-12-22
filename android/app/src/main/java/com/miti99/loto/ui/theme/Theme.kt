package com.miti99.loto.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import com.miti99.loto.settings.ThemeSetting

/**
 * Palette lifted from the web app (`web/src/app.css` + the Tailwind classes
 * used in its components) so the native board reads identically. Light =
 * warm cream festive; dark = near-black navy.
 */
data class LotoPalette(
    val background: Color,
    val foreground: Color,
    /** Sky-blue brand accent for section bands and frames. */
    val sectionAccent: Color,
    val sectionBandBg: Color,
    /** Page title + primary action (web rose-600 / rose-400). */
    val title: Color,
    val subtitle: Color,
    val buttonPrimary: Color,
    val buttonSecondaryBg: Color,
    val buttonSecondaryText: Color,
    val buttonSecondaryBorder: Color,
    // Player card cells
    val cellBorder: Color,
    val cellBg: Color,
    val cellText: Color,
    val cellCrossedBg: Color,
    val cellCrossedText: Color,
    val cellWinBg: Color,
    val cellWinText: Color,
    val crossStroke: Color,
    val crossWinStroke: Color,
    /** Awaited cell: fill and inset ring. */
    val waitingBg: Color,
    val waitingRing: Color,
    /** Ring on the label band of a section with a waiting row. */
    val sectionWaitingRing: Color,
    val toastBg: Color,
    val toastText: Color,
    // Kinh dialog
    val dialogBg: Color,
    val dialogText: Color,
    val kinhTitle: Color,
    val kinhAllCalled: Color,
    /** Numbers of the row the caller has not drawn. */
    val kinhUncalled: Color,
    // Master panel
    val masterHeading: Color,
    val masterNewGame: Color,
    val masterDraw: Color,
    /** Number token: solid fill, painted ring, digits. */
    val tokenBg: Color,
    val tokenBorder: Color,
    val tokenText: Color,
    val uncalledText: Color,
    val lastCalledRing: Color,
    val boardBg: Color,
    val boardBorder: Color,
    val boardCellBorder: Color,
    val countdownTrack: Color,
    val countdownArc: Color,
    /** Dim overlay drawn over empty cells in dark mode (web: black/15). */
    val emptyCellDim: Color,
    // Bunting under the status bar
    val buntingString: Color,
    val buntingRose: Color,
    val buntingAmber: Color,
    val buntingSky: Color,
    val buntingPlain: Color,
    val buntingPlainBorder: Color,
)

private val Light = LotoPalette(
    background = Color(0xFFFFFBEB),
    foreground = Color(0xFF1E293B),
    sectionAccent = Color(0xFF1565C0),
    sectionBandBg = Color(0xC7E8F0FA),
    title = Color(0xFFE11D48),
    subtitle = Color(0xFF475569),
    buttonPrimary = Color(0xFFE11D48),
    buttonSecondaryBg = Color.White,
    buttonSecondaryText = Color(0xFF334155),
    buttonSecondaryBorder = Color(0xFFCBD5E1),
    cellBorder = Color(0x8094A3B8),
    cellBg = Color.White,
    cellText = Color.Black,
    cellCrossedBg = Color(0xFFFEF2F2),
    cellCrossedText = Color(0xFFB91C1C),
    cellWinBg = Color(0xFFBAE6FD),
    cellWinText = Color(0xFF0369A1),
    crossStroke = Color(0xFFEF4444),
    crossWinStroke = Color(0xFF0284C7),
    waitingBg = Color(0xFFFEF3C7),
    waitingRing = Color(0xFFB45309),
    sectionWaitingRing = Color(0xFFF59E0B),
    toastBg = Color(0xFFFBBF24),
    toastText = Color(0xFF451A03),
    dialogBg = Color.White,
    dialogText = Color(0xFF334155),
    kinhTitle = Color(0xFFB45309),
    kinhAllCalled = Color(0xFF0369A1),
    kinhUncalled = Color(0xFFB91C1C),
    masterHeading = Color(0xFFB45309),
    masterNewGame = Color(0xFFB45309),
    masterDraw = Color(0xFF0369A1),
    tokenBg = Color(0xFFFDE68A),
    tokenBorder = Color(0xFF0284C7),
    tokenText = Color(0xFF0369A1),
    uncalledText = Color(0xFF64748B),
    lastCalledRing = Color(0xFFEF4444),
    boardBg = Color.White,
    boardBorder = Color(0xFFCBD5E1),
    boardCellBorder = Color(0xFFE2E8F0),
    countdownTrack = Color(0xFFE2E8F0),
    countdownArc = Color(0xFFF59E0B),
    emptyCellDim = Color.Transparent,
    buntingString = Color(0xFF94A3B8),
    buntingRose = Color(0xFFE11D48),
    buntingAmber = Color(0xFFFBBF24),
    buntingSky = Color(0xFF0284C7),
    buntingPlain = Color.White,
    buntingPlainBorder = Color(0xFFCBD5E1),
)

private val Dark = LotoPalette(
    background = Color(0xFF050813),
    foreground = Color(0xFFE2E8F0),
    sectionAccent = Color(0xFF64B5F6),
    sectionBandBg = Color(0x660D47A1),
    title = Color(0xFFFB7185),
    subtitle = Color(0xFFCBD5E1),
    buttonPrimary = Color(0xFFE11D48),
    buttonSecondaryBg = Color(0xFF1E293B),
    buttonSecondaryText = Color(0xFFE2E8F0),
    buttonSecondaryBorder = Color(0xFF475569),
    cellBorder = Color(0x66475569),
    cellBg = Color(0xFF1E293B),
    cellText = Color(0xFFF1F5F9),
    cellCrossedBg = Color(0x66450A0A),
    cellCrossedText = Color(0xFFFCA5A5),
    cellWinBg = Color(0x990C4A6E),
    cellWinText = Color(0xFFBAE6FD),
    crossStroke = Color(0xFFEF4444),
    crossWinStroke = Color(0xFF0284C7),
    waitingBg = Color(0xFF4D3A17),
    waitingRing = Color(0xFFFBBF24),
    sectionWaitingRing = Color(0xFFF59E0B),
    toastBg = Color(0xFFFBBF24),
    toastText = Color(0xFF451A03),
    dialogBg = Color(0xFF1E293B),
    dialogText = Color(0xFFE2E8F0),
    kinhTitle = Color(0xFFFBBF24),
    kinhAllCalled = Color(0xFF7DD3FC),
    kinhUncalled = Color(0xFFFCA5A5),
    masterHeading = Color(0xFFFBBF24),
    masterNewGame = Color(0xFFB45309),
    masterDraw = Color(0xFF0369A1),
    tokenBg = Color(0xFFFEF3C7),
    tokenBorder = Color(0xFF38BDF8),
    tokenText = Color(0xFF0369A1),
    uncalledText = Color(0xFF94A3B8),
    lastCalledRing = Color(0xFFF87171),
    boardBg = Color(0xFF1E293B),
    boardBorder = Color(0xFF334155),
    boardCellBorder = Color(0xFF334155),
    countdownTrack = Color(0xFF334155),
    countdownArc = Color(0xFFFBBF24),
    emptyCellDim = Color(0x26000000),
    buntingString = Color(0xFF64748B),
    buntingRose = Color(0xFFFB7185),
    buntingAmber = Color(0xFFFBBF24),
    buntingSky = Color(0xFF38BDF8),
    buntingPlain = Color(0xFF334155),
    buntingPlainBorder = Color(0xFF475569),
)

val LocalLotoPalette = staticCompositionLocalOf { Light }

/**
 * Condensed heavy digits — the Tân Tân card look (web `.tan-tan-num`, which
 * self-hosts Roboto Condensed Bold; Android ships it as the system
 * sans-serif-condensed family).
 */
val CondensedNumberFont = FontFamily(
    Font(DeviceFontFamilyName("sans-serif-condensed"), weight = FontWeight.Bold),
)

object LotoTheme {
    val palette: LotoPalette
        @Composable @ReadOnlyComposable get() = LocalLotoPalette.current
}

/** Whether this setting means the dark palette right now; AUTO follows the system. */
@Composable
@ReadOnlyComposable
fun ThemeSetting.isDark(): Boolean = when (this) {
    ThemeSetting.AUTO -> isSystemInDarkTheme()
    ThemeSetting.LIGHT -> false
    ThemeSetting.DARK -> true
}

@Composable
fun LotoTheme(
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    val palette = if (dark) Dark else Light
    // Every role a Material component here falls back to is set, so sheets,
    // sliders and disabled buttons never show the lavender baseline.
    val colorScheme = if (dark) {
        darkColorScheme(
            primary = palette.title,
            onPrimary = palette.background,
            background = palette.background,
            surface = palette.dialogBg,
            surfaceContainerLow = palette.dialogBg,
            surfaceContainerHigh = palette.dialogBg,
            onBackground = palette.foreground,
            onSurface = palette.foreground,
            onSurfaceVariant = palette.subtitle,
            secondaryContainer = Color(0xFF475569),
            outline = Color(0xFF475569),
            outlineVariant = Color(0xFF475569),
        )
    } else {
        lightColorScheme(
            primary = palette.title,
            background = palette.background,
            surface = palette.dialogBg,
            surfaceContainerLow = palette.dialogBg,
            surfaceContainerHigh = palette.dialogBg,
            onBackground = palette.foreground,
            onSurface = palette.foreground,
            onSurfaceVariant = palette.subtitle,
            secondaryContainer = Color(0xFFE2E8F0),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFCBD5E1),
        )
    }
    CompositionLocalProvider(LocalLotoPalette provides palette) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}

/**
 * Text style of every game number. The size is given in dp and does not
 * follow the system font scale: the digits have to stay inside their cell or
 * token, and the in-app "Cỡ chữ bảng" setting is their size control.
 */
@Composable
@ReadOnlyComposable
fun gameNumberStyle(size: Dp): TextStyle = TextStyle(
    fontFamily = CondensedNumberFont,
    fontWeight = FontWeight.Bold,
    fontSize = with(LocalDensity.current) { size.toSp() },
    letterSpacing = (-0.04).em,
)
