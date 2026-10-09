package cl.therionlabs.espacios.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = AzulDuoc,
    onPrimary = Color.White,
    secondary = AmarilloDuoc,
    onSecondary = AzulDuoc,
    background = GrisFondo,
    onBackground = TextoOscuro,
    surface = Color.White,
    onSurface = TextoOscuro
)

private val DarkColorScheme = darkColorScheme(
    primary = AmarilloDuoc,
    onPrimary = AzulDuoc,
    secondary = AmarilloDuoc,
    onSecondary = AzulDuoc
)

@Composable
fun TherionEspaciosTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}