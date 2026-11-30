package br.com.cafeteria.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import br.com.cafeteria.domain.model.Categoria

private val CoresClaras = lightColorScheme(
    primary = Color(0xFF6F4E37),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF6DEC8),
    onPrimaryContainer = Color(0xFF2B1707),
    secondary = Color(0xFF8D5B2E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDCC0),
    onSecondaryContainer = Color(0xFF2F1500),
    tertiary = Color(0xFF5B6B3A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDFEFB8),
    onTertiaryContainer = Color(0xFF192000),
    background = Color(0xFFFFF8F0),
    onBackground = Color(0xFF211A14),
    surface = Color(0xFFFFF8F0),
    onSurface = Color(0xFF211A14),
    surfaceVariant = Color(0xFFEFE0D2),
    onSurfaceVariant = Color(0xFF50453A),
    outline = Color(0xFF827568),
    outlineVariant = Color(0xFFD4C4B5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF2E8),
    surfaceContainer = Color(0xFFF7ECE1),
    surfaceContainerHigh = Color(0xFFF1E6DB),
    surfaceContainerHighest = Color(0xFFEBE0D5),
)

private val CoresEscuras = darkColorScheme(
    primary = Color(0xFFE6BE9A),
    onPrimary = Color(0xFF432B15),
    primaryContainer = Color(0xFF5B4029),
    onPrimaryContainer = Color(0xFFFFDCC0),
    secondary = Color(0xFFE3C0A0),
    onSecondary = Color(0xFF422C17),
    secondaryContainer = Color(0xFF5A4230),
    onSecondaryContainer = Color(0xFFFFDCC0),
    tertiary = Color(0xFFC3D39E),
    onTertiary = Color(0xFF2E3A10),
    tertiaryContainer = Color(0xFF445225),
    onTertiaryContainer = Color(0xFFDFEFB8),
    background = Color(0xFF18120D),
    onBackground = Color(0xFFEDE0D5),
    surface = Color(0xFF18120D),
    onSurface = Color(0xFFEDE0D5),
    surfaceVariant = Color(0xFF50453A),
    onSurfaceVariant = Color(0xFFD4C4B5),
    outline = Color(0xFF9C8E80),
    outlineVariant = Color(0xFF50453A),
    surfaceContainerLowest = Color(0xFF120D08),
    surfaceContainerLow = Color(0xFF211A14),
    surfaceContainer = Color(0xFF251E18),
    surfaceContainerHigh = Color(0xFF302822),
    surfaceContainerHighest = Color(0xFF3B332C),
)

@Composable
fun CafeteriaTheme(
    temaEscuro: Boolean = isSystemInDarkTheme(),
    conteudo: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (temaEscuro) CoresEscuras else CoresClaras,
        content = conteudo,
    )
}

fun Categoria.cor(): Color = when (this) {
    Categoria.CAFE -> Color(0xFF8B5E3C)
    Categoria.DOCE -> Color(0xFFB5536C)
    Categoria.GELADO -> Color(0xFF3C7CA6)
    Categoria.SALGADO -> Color(0xFFB7791F)
}
