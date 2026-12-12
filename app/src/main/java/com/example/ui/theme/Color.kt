package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

// Exact SV AI Desktop Palette from gui/theme.py (class C)
val SvBg = Color(0xFF07040F)
val SvPanel = Color(0xFF0D0A1A)
val SvPanel2 = Color(0xFF120E24)
val SvBorder = Color(0xFF2A2352)
val SvBorderBright = Color(0xFF6B4BC4)
val SvBorderAccent = Color(0xFF46309A)

val SvCyan = Color(0xFF00D4FF)
val SvPriDim = Color(0xFF1689AA)
val SvPriGhost = Color(0xFF101A38)

val SvIndigo = Color(0xFFA855F7)      // C.ACC (violet)
val SvMagenta = Color(0xFFE879F9)     // C.ACC2 (magenta)
val SvSuccess = Color(0xFF00FF88)     // C.GREEN
val SvGreenDim = Color(0xFF00AA55)    // C.GREEN_D
val SvError = Color(0xFFFF3355)       // C.RED
val SvMutedPink = Color(0xFFF472B6)   // C.MUTED_C
val SvWarning = Color(0xFFFFB020)

val SvTextPrimary = Color(0xFF9BEAFF) // C.TEXT
val SvTextDim = Color(0xFF6B7BA8)     // C.TEXT_DIM
val SvTextMed = Color(0xFF8AA8D8)     // C.TEXT_MED
val SvWhite = Color(0xFFF0E9FF)       // C.WHITE
val SvBarBg = Color(0xFF0F0C22)       // C.BAR_BG

/**
 * Hue-shifted live HUD palette replicating gui/theme.py's apply_ui_accent().
 */
data class SvHudPalette(
    val isDark: Boolean = true,
    val bg: Color = SvBg,
    val panel: Color = SvPanel,
    val panel2: Color = SvPanel2,
    val border: Color = SvBorder,
    val borderBright: Color = SvBorderBright,
    val borderAccent: Color = SvBorderAccent,
    val pri: Color = SvCyan,
    val priDim: Color = SvPriDim,
    val priGhost: Color = SvPriGhost,
    val acc: Color = SvIndigo,
    val acc2: Color = SvMagenta,
    val green: Color = SvSuccess,
    val red: Color = SvError,
    val mutedC: Color = SvMutedPink,
    val text: Color = SvTextPrimary,
    val textDim: Color = SvTextDim,
    val textMed: Color = SvTextMed,
    val white: Color = SvWhite,
    val barBg: Color = SvBarBg
) {
    fun blendPri(alpha: Float): Color {
        val k = alpha.coerceIn(0f, 1f)
        return Color(
            red = bg.red + (pri.red - bg.red) * k,
            green = bg.green + (pri.green - bg.green) * k,
            blue = bg.blue + (pri.blue - bg.blue) * k,
            alpha = 1f
        )
    }

    fun blendCol(col: Color, alpha: Float): Color {
        val k = alpha.coerceIn(0f, 1f)
        return Color(
            red = bg.red + (col.red - bg.red) * k,
            green = bg.green + (col.green - bg.green) * k,
            blue = bg.blue + (col.blue - bg.blue) * k,
            alpha = 1f
        )
    }

    companion object {
        fun fromAccentHex(hex: String, darkTheme: Boolean = true): SvHudPalette {
            val clean = hex.trim().lowercase()
            val valid = clean.startsWith("#") && clean.length == 7
            val rgb = if (valid) clean.drop(1).toIntOrNull(16) else null
            if (rgb == null) {
                return if (darkTheme) SvHudPalette() else lightPalette(SvCyan, SvIndigo, SvMagenta)
            }
            val targetHsv = FloatArray(3)
            android.graphics.Color.RGBToHSV((rgb shr 16) and 0xFF, (rgb shr 8) and 0xFF, rgb and 0xFF, targetHsv)

            val baseHsv = FloatArray(3)
            android.graphics.Color.RGBToHSV(0x00, 0xD4, 0xFF, baseHsv)
            val dh = targetHsv[0] - baseHsv[0]
            val desaturate = targetHsv[1] < 0.08f

            fun shift(baseColor: Color): Color {
                val r = (baseColor.red * 255f).roundToInt()
                val g = (baseColor.green * 255f).roundToInt()
                val b = (baseColor.blue * 255f).roundToInt()
                val hsv = FloatArray(3)
                android.graphics.Color.RGBToHSV(r, g, b, hsv)
                hsv[0] = ((hsv[0] + dh) % 360f + 360f) % 360f
                if (desaturate) hsv[1] *= 0.15f
                return Color(android.graphics.Color.HSVToColor(hsv))
            }

            if (!darkTheme) {
                return lightPalette(
                    pri = shift(Color(0xFF0077CC)),
                    acc = SvIndigo,
                    acc2 = SvMagenta
                )
            }

            return SvHudPalette(
                isDark = true,
                bg = shift(SvBg),
                panel = shift(SvPanel),
                panel2 = shift(SvPanel2),
                border = shift(SvBorder),
                borderBright = shift(SvBorderBright),
                borderAccent = shift(SvBorderAccent),
                pri = shift(SvCyan),
                priDim = shift(SvPriDim),
                priGhost = shift(SvPriGhost),
                text = shift(SvTextPrimary),
                textDim = shift(SvTextDim),
                textMed = shift(SvTextMed),
                white = shift(SvWhite),
                barBg = shift(SvBarBg)
            )
        }

        private fun lightPalette(pri: Color, acc: Color, acc2: Color): SvHudPalette {
            return SvHudPalette(
                isDark = false,
                bg = Color(0xFFF1F5FB),
                panel = Color(0xFFFFFFFF),
                panel2 = Color(0xFFE7EFFA),
                border = Color(0xFFC5D5EC),
                borderBright = Color(0xFF8FB0DF),
                borderAccent = Color(0xFF6B8FD1),
                pri = pri,
                priDim = Color(0xFF0284C7),
                priGhost = Color(0xFFDCEBFF),
                acc = acc,
                acc2 = acc2,
                green = Color(0xFF059669),
                red = Color(0xFFDC2626),
                mutedC = Color(0xFFDB2777),
                text = Color(0xFF0F294A),
                textDim = Color(0xFF566B8A),
                textMed = Color(0xFF314766),
                white = Color(0xFF0A1429),
                barBg = Color(0xFFE2EBF7)
            )
        }
    }
}
