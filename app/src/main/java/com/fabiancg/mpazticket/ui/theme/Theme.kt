package com.fabiancg.mpazticket.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)


private val EsquemaRetro = lightColorScheme(
    primary = AzulMPAZ, onPrimary = Color.White,
    secondary = NaranjaMPAZ, onSecondary = Color.White,
    tertiary = RojoLogoMPAZ, onTertiary = Color.White,
    background = CelesteFondo, onBackground = AzulOscuroMPAZ,
    surface = Color.White, onSurface = AzulOscuroMPAZ,
    surfaceVariant = CelestePanel, onSurfaceVariant = AzulOscuroMPAZ,
    surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    surfaceContainerHighest = CelestePanel,   // color por defecto de las tarjetas (Card)
    outline = AzulMPAZ
)

/** Esquinas más redondeadas en tarjetas, campos y menús. */
private val FormasRetro = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

/**
 * Tema de la app. Por defecto usa SIEMPRE el estilo retro celeste (no el modo oscuro del teléfono ni los
 * colores dinámicos de Android 12+).
 * CÓMO VERIFICAR: pase retro = false para volver al aspecto Material anterior.
 */
@Composable
fun MPAZTicketTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    retro: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        retro -> EsquemaRetro
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> lightColorScheme(primary = Purple40, secondary = PurpleGrey40, tertiary = Pink40)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = if (retro) FormasRetro else MaterialTheme.shapes,
        content = content
    )
}
