package cib.erpipa.shoplist.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Win95ColorScheme = lightColorScheme(
    primary = Color(0xFF000080), // Classic dark blue title bar
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF808080),
    onSecondary = Color(0xFF000000),
    tertiary = Color(0xFF000080),
    background = Color(0xFF008080), // Classic Win95 Teal desktop background (#008080)
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFFC0C0C0), // Classic Win95 gray for windows/panels (#C0C0C0)
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFDFDFDF),
    onSurfaceVariant = Color(0xFF404040),
    error = Color(0xFF800000),
    onError = Color(0xFFFFFFFF),
)

@Composable
fun ShopListTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = Win95ColorScheme,
        typography = Typography,
        shapes = Win97Shapes,
        content = content
    )
}
