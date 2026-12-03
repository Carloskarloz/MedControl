package com.example.miappmedica.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = AzulPrincipal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F0FF),
    onPrimaryContainer = AzulProfundo,
    secondary = Turquesa,
    onSecondary = AzulProfundo,
    secondaryContainer = Color(0xFFDDF9F5),
    onSecondaryContainer = AzulProfundo,
    tertiary = AzulProfundo,
    background = FondoMedControl,
    onBackground = TextoPrincipal,
    surface = SuperficieMedControl,
    onSurface = TextoPrincipal,
    surfaceVariant = Color(0xFFEDF2F7),
    onSurfaceVariant = TextoSecundario,
    outline = BordeSuave,
    error = RojoAlerta,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF79AFFF),
    onPrimary = Color(0xFF082D59),
    primaryContainer = Color(0xFF174B83),
    onPrimaryContainer = Color(0xFFD8E7FF),
    secondary = Color(0xFF65DED1),
    onSecondary = Color(0xFF003731),
    tertiary = Color(0xFF9DBFEA),
    background = Color(0xFF101C29),
    onBackground = Color(0xFFE8F0F7),
    surface = Color(0xFF192838),
    onSurface = Color(0xFFE8F0F7),
    surfaceVariant = Color(0xFF293B4C),
    onSurfaceVariant = Color(0xFFB7C5D3),
    outline = Color(0xFF526779),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF5F0000)
)

@Composable
fun MiAppMedicaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}