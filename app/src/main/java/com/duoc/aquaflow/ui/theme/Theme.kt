package com.duoc.aquaflow.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Paleta fija del MVP: no depende del fondo de pantalla del teléfono.
private val AquaFlowColors = lightColorScheme(
    primary = AquaAzulAccion,
    onPrimary = AquaBlanco,
    primaryContainer = AquaAzulAccionSuave,
    onPrimaryContainer = AquaAzul,
    secondary = AquaAzul,
    onSecondary = AquaBlanco,
    secondaryContainer = AquaGrisSuave,
    onSecondaryContainer = AquaAzul,
    tertiary = AquaVerde,
    onTertiary = AquaBlanco,
    tertiaryContainer = Color(0xFFD9F3E8),
    onTertiaryContainer = Color(0xFF005B43),
    background = AquaGrisSuave,
    onBackground = AquaAzul,
    surface = AquaBlanco,
    onSurface = AquaAzul,
    surfaceVariant = AquaAzulAccionSuave,
    surfaceContainerLowest = AquaBlanco,
    surfaceContainerLow = AquaGrisSuave,
    surfaceContainer = AquaGrisSuave,
    surfaceContainerHigh = AquaAzulAccionSuave,
    surfaceContainerHighest = AquaAzulSeparador,
    onSurfaceVariant = AquaTextoSecundario,
    surfaceTint = AquaAzulAcento,
    outline = AquaAzulBorde,
    outlineVariant = AquaAzulSeparador,
    error = AquaRojoEstado,
    onError = AquaBlanco,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    inverseSurface = AquaAzul,
    inverseOnSurface = AquaBlanco,
    inversePrimary = AquaAzulAccionSuave
)

private val AquaFlowDarkColors = darkColorScheme(
    primary = AquaAzulSeparador,
    onPrimary = AquaAzul,
    primaryContainer = Color(0xFF283B4E),
    onPrimaryContainer = AquaAzulAccionSuave,
    secondary = Color(0xFFC4C8D0),
    onSecondary = Color(0xFF22262E),
    secondaryContainer = Color(0xFF21242D),
    onSecondaryContainer = Color(0xFFE9EBEF),
    tertiary = Color(0xFF85DCC0),
    onTertiary = Color(0xFF07382B),
    tertiaryContainer = Color(0xFF153D34),
    onTertiaryContainer = Color(0xFFB4EFDA),
    background = Color(0xFF15181D),
    onBackground = Color(0xFFF1F2F4),
    surface = Color(0xFF21242D),
    onSurface = Color(0xFFF1F2F4),
    surfaceVariant = Color(0xFF292D36),
    onSurfaceVariant = Color(0xFFC4C8D0),
    surfaceContainerLowest = Color(0xFF15181D),
    surfaceContainerLow = Color(0xFF1B1E25),
    surfaceContainer = Color(0xFF21242D),
    surfaceContainerHigh = Color(0xFF292D36),
    surfaceContainerHighest = Color(0xFF323641),
    surfaceTint = AquaAzulSeparador,
    outline = Color(0xFF777D89),
    outlineVariant = Color(0xFF383840),
    error = Color(0xFFFFB4AE),
    onError = Color(0xFF570F11),
    errorContainer = Color(0xFF54272B),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val LocalTemaOscuro = staticCompositionLocalOf { false }

@Composable
internal fun colorTema(claro: Color, oscuro: Color): Color =
    if (LocalTemaOscuro.current) oscuro else claro

internal val AzulAccionOscura = Color(0xFF466B92)
internal val AzulSeleccionOscura = Color(0xFF344D66)
internal val FondoModal = Color(0xFF101010).copy(alpha = 0.42f)
internal val VerdeSeleccionOscuro = Color(0xFF087E60)
internal val RojoSeleccionOscuro = Color(0xFFB44052)
internal val AmbarSeleccionOscuro = Color(0xFF98601D)
internal val AmbarTextoOscuro = Color(0xFFFFD49B)

@Composable
internal fun coloresBotonPrincipal() = ButtonDefaults.buttonColors(
    containerColor = colorTema(MaterialTheme.colorScheme.primary, AzulAccionOscura),
    contentColor = colorTema(MaterialTheme.colorScheme.onPrimary, Color.White)
)

@Composable
fun AquaFlowTheme(oscuro: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )
    CompositionLocalProvider(LocalTemaOscuro provides oscuro) {
        MaterialTheme(colorScheme = if (oscuro) AquaFlowDarkColors else AquaFlowColors, typography = Typography, shapes = shapes) {
            Surface(color = MaterialTheme.colorScheme.background, content = content)
        }
    }
}
