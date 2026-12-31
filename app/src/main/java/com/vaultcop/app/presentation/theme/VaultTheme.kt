package com.vaultcop.app.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.vaultcop.app.domain.usecase.ThousandsSeparator

enum class VaultThemeStyle(val displayName: String, val subtitle: String) {
    LIQUID_GLASS_NOCTURNO("Liquid Glass Nocturno", "Oscuro translúcido con acento cian"),
    ESMERALDA_BOVEDA("Esmeralda Bóveda", "Verde profundo financiero"),
    AMBAR_SOLAR("Ámbar Solar", "Oscuro cálido con detalles dorados"),
    MINIMAL_CLARO("Minimal Claro", "Superficie clara de alto contraste"),
    GRAFITO_OLED("Grafito OLED", "Negro puro para pantallas AMOLED"),
    BANCA_PRIVADA("Banca Privada", "Ejecutivo · Glass sobrio")
}

data class CustomTheme(
    val id: String,
    val name: String,
    val subtitle: String,
    val primaryHex: String,
    val bgHex: String,
    val cardBgHex: String,
    val incomeHex: String,
    val expenseHex: String
) {
    fun toPalette(): VaultColorPalette {
        val primary = parseHexColorSafe(primaryHex, Color(0xFF6EE7B7))
        val bg = parseHexColorSafe(bgHex, Color(0xFF0E1318))
        val cardBg = parseHexColorSafe(cardBgHex, Color(0xC818202A))
        val income = parseHexColorSafe(incomeHex, Color(0xFF22C55E))
        val expense = parseHexColorSafe(expenseHex, Color(0xFFF43F5E))
        return VaultColorPalette(
            backgroundBrush = Brush.verticalGradient(listOf(bg, bg, bg)),
            cardBackground = cardBg,
            cardBorder = primary.copy(alpha = 0.5f),
            navBarBackground = bg,
            textPrimary = Color(0xFFF1F5F9),
            textSecondary = Color(0xFFCBD5E1),
            primaryAccent = primary,
            onPrimaryAccent = Color(0xFF062033),
            incomeColor = income,
            expenseColor = expense,
            warningColor = Color(0xFFEAB308),
            isDark = true
        )
    }

    fun serialize(): String = listOf(id, name, subtitle, primaryHex, bgHex, cardBgHex, incomeHex, expenseHex).joinToString("##")

    companion object {
        fun deserialize(raw: String): CustomTheme? {
            val parts = raw.split("##")
            if (parts.size < 8) return null
            return CustomTheme(parts[0], parts[1], parts[2], parts[3], parts[4], parts[5], parts[6], parts[7])
        }
    }
}

fun parseHexColorSafe(hex: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

@Immutable
data class VaultColorPalette(
    val backgroundBrush: Brush,
    val cardBackground: Color,
    val cardBorder: Color,
    val navBarBackground: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val primaryAccent: Color,
    val onPrimaryAccent: Color,
    val incomeColor: Color,
    val expenseColor: Color,
    val warningColor: Color,
    val isDark: Boolean
)

private val LiquidGlassNocturnoPalette = VaultColorPalette(
    backgroundBrush = Brush.verticalGradient(
        listOf(Color(0xFF0A0F1E), Color(0xFF101B33), Color(0xFF0B1220))
    ),
    cardBackground = Color(0x28FFFFFF),
    cardBorder = Color(0x3894C5FF),
    navBarBackground = Color(0xD9111B2E),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    primaryAccent = Color(0xFF38BDF8),
    onPrimaryAccent = Color(0xFF062033),
    incomeColor = Color(0xFF34D399),
    expenseColor = Color(0xFFFB7185),
    warningColor = Color(0xFFFBBF24),
    isDark = true
)

private val EsmeraldaBovedaPalette = VaultColorPalette(
    backgroundBrush = Brush.verticalGradient(
        listOf(Color(0xFF051A16), Color(0xFF092A23), Color(0xFF041411))
    ),
    cardBackground = Color(0x2434D399),
    cardBorder = Color(0x3D6EE7B7),
    navBarBackground = Color(0xE608241E),
    textPrimary = Color(0xFFECFDF5),
    textSecondary = Color(0xFF9CAFA9),
    primaryAccent = Color(0xFF10B981),
    onPrimaryAccent = Color(0xFF032319),
    incomeColor = Color(0xFF4ADE80),
    expenseColor = Color(0xFFF87171),
    warningColor = Color(0xFFFACC15),
    isDark = true
)

private val AmbarSolarPalette = VaultColorPalette(
    backgroundBrush = Brush.verticalGradient(
        listOf(Color(0xFF1A1208), Color(0xFF2B1D0C), Color(0xFF140D05))
    ),
    cardBackground = Color(0x26F59E0B),
    cardBorder = Color(0x40FCD34D),
    navBarBackground = Color(0xE622160A),
    textPrimary = Color(0xFFFFFBEB),
    textSecondary = Color(0xFFD6C2A3),
    primaryAccent = Color(0xFFF59E0B),
    onPrimaryAccent = Color(0xFF2B1700),
    incomeColor = Color(0xFF4ADE80),
    expenseColor = Color(0xFFFB7185),
    warningColor = Color(0xFFFDE047),
    isDark = true
)

private val MinimalClaroPalette = VaultColorPalette(
    backgroundBrush = Brush.verticalGradient(
        listOf(Color(0xFFF8FAFC), Color(0xFFEEF2F6), Color(0xFFE2E8F0))
    ),
    cardBackground = Color(0xE6FFFFFF),
    cardBorder = Color(0x220F172A),
    navBarBackground = Color(0xF2FFFFFF),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    primaryAccent = Color(0xFF0284C7),
    onPrimaryAccent = Color(0xFFFFFFFF),
    incomeColor = Color(0xFF059669),
    expenseColor = Color(0xFFE11D48),
    warningColor = Color(0xFFD97706),
    isDark = false
)

private val GrafitoOledPalette = VaultColorPalette(
    backgroundBrush = Brush.verticalGradient(
        listOf(Color(0xFF000000), Color(0xFF0A0A0A), Color(0xFF000000))
    ),
    cardBackground = Color(0xFF141414),
    cardBorder = Color(0xFF2A2A2A),
    navBarBackground = Color(0xF20C0C0C),
    textPrimary = Color(0xFFFAFAFA),
    textSecondary = Color(0xFFA1A1AA),
    primaryAccent = Color(0xFFA78BFA),
    onPrimaryAccent = Color(0xFF1E103D),
    incomeColor = Color(0xFF22C55E),
    expenseColor = Color(0xFFEF4444),
    warningColor = Color(0xFFEAB308),
    isDark = true
)

private val BancaPrivadaPalette = VaultColorPalette(
    backgroundBrush = Brush.verticalGradient(
        listOf(Color(0xFF0E1318), Color(0xFF131A22), Color(0xFF0B0F14))
    ),
    cardBackground = Color(0xC818202A),
    cardBorder = Color(0xFF2E94A3B8),
    navBarBackground = Color(0xE60E1318),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFFCBD5E1),
    primaryAccent = Color(0xFF6EE7B7),
    onPrimaryAccent = Color(0xFF062033),
    incomeColor = Color(0xFF22C55E),
    expenseColor = Color(0xFFF43F5E),
    warningColor = Color(0xFFEAB308),
    isDark = true
)

val LocalVaultColors = staticCompositionLocalOf { LiquidGlassNocturnoPalette }
val LocalThousandsSeparator = staticCompositionLocalOf { ThousandsSeparator.DOT }

private val VaultTypography = Typography(
    displaySmall = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelSmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

fun paletteFor(style: VaultThemeStyle): VaultColorPalette = when (style) {
    VaultThemeStyle.LIQUID_GLASS_NOCTURNO -> LiquidGlassNocturnoPalette
    VaultThemeStyle.ESMERALDA_BOVEDA -> EsmeraldaBovedaPalette
    VaultThemeStyle.AMBAR_SOLAR -> AmbarSolarPalette
    VaultThemeStyle.MINIMAL_CLARO -> MinimalClaroPalette
    VaultThemeStyle.GRAFITO_OLED -> GrafitoOledPalette
    VaultThemeStyle.BANCA_PRIVADA -> BancaPrivadaPalette
}

@Composable
fun VaultCopTheme(
    palette: VaultColorPalette = BancaPrivadaPalette,
    thousandsSeparator: ThousandsSeparator = ThousandsSeparator.DOT,
    content: @Composable () -> Unit
) {
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primaryAccent,
            onPrimary = palette.onPrimaryAccent,
            surface = palette.navBarBackground,
            onSurface = palette.textPrimary,
            background = Color.Transparent,
            onBackground = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = palette.primaryAccent,
            onPrimary = palette.onPrimaryAccent,
            surface = palette.navBarBackground,
            onSurface = palette.textPrimary,
            background = Color.Transparent,
            onBackground = palette.textPrimary
        )
    }

    CompositionLocalProvider(
        LocalVaultColors provides palette,
        LocalThousandsSeparator provides thousandsSeparator
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VaultTypography,
            content = content
        )
    }
}
