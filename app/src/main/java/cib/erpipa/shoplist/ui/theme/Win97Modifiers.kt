package cib.erpipa.shoplist.ui.theme

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Win97Light = Color(0xFFFFFFFF)

/**
 * Modificador para aplicar el borde biselado 3D doble clásico de Windows 97 usando drawWithContent
 * para garantizar que siempre se dibuje por encima del contenido y nunca sea cubierto.
 */
fun Modifier.win97Border(isRaised: Boolean = true): Modifier = this.drawWithContent {
    drawContent() // Dibuja el contenido de la tarjeta/ventana primero

    val outerLight = if (isRaised) Color.White else Color.Black
    val innerLight = if (isRaised) Color(0xFFDFDFDF) else Color(0xFF808080)
    val outerDark = if (isRaised) Color.Black else Color.White
    val innerDark = if (isRaised) Color(0xFF808080) else Color(0xFFDFDFDF)

    val w = size.width
    val h = size.height

    // Borde exterior superior e izquierdo
    drawLine(color = outerLight, start = Offset(0f, 0f), end = Offset(w, 0f), strokeWidth = 2f)
    drawLine(color = outerLight, start = Offset(0f, 0f), end = Offset(0f, h), strokeWidth = 2f)

    // Borde interior superior e izquierdo
    drawLine(color = innerLight, start = Offset(2f, 2f), end = Offset(w - 2f, 2f), strokeWidth = 2f)
    drawLine(color = innerLight, start = Offset(2f, 2f), end = Offset(2f, h - 2f), strokeWidth = 2f)

    // Borde exterior inferior y derecho
    drawLine(color = outerDark, start = Offset(0f, h - 2f), end = Offset(w, h - 2f), strokeWidth = 2f)
    drawLine(color = outerDark, start = Offset(w - 2f, 0f), end = Offset(w - 2f, h), strokeWidth = 2f)

    // Borde interior inferior y derecho
    drawLine(color = innerDark, start = Offset(2f, h - 4f), end = Offset(w - 2f, h - 4f), strokeWidth = 2f)
    drawLine(color = innerDark, start = Offset(w - 4f, 2f), end = Offset(w - 4f, h - 2f), strokeWidth = 2f)
}

/**
 * Tarjeta con estilo Windows 97 (bordes 3D clásico).
 */
@Composable
fun Win97Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier
            .win97Border(isRaised = true)
            .clickable { onClick() }
    } else {
        modifier.win97Border(isRaised = true)
    }

    Box(
        modifier = cardModifier
            .background(Win97Gray)
            .padding(12.dp)
    ) {
        Column {
            content()
        }
    }
}

/**
 * Botón clásico de Windows 97 (con bisel 3D elevado).
 */
@Composable
fun Win97Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    Box(
        modifier = modifier
            .win97Border(isRaised = enabled)
            .clickable(enabled = enabled) { onClick() }
            .background(Win97Gray)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            content()
        }
    }
}

/**
 * Campo de texto clásico de Windows 97 (con bisel 3D hundido y fondo blanco).
 */
@Composable
fun Win97TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .win97Border(isRaised = false) // Hundido
            .background(Color.White)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            enabled = enabled,
            textStyle = TextStyle(
                color = Color.Black,
                fontSize = 14.sp
            ),
            decorationBox = { innerTextField ->
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
                innerTextField()
            }
        )
    }
}

/**
 * Componente que envuelve contenido en una ventana clásica de Windows 97 con barra de título azul.
 */
@Composable
fun Win97Window(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .win97Border(isRaised = true)
            .padding(4.dp)
    ) {
        // Barra de título de Windows 97
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Win97Blue)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = Win97Light,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f)
            )
            // Botones de ventana (_ [] X)
            Row {
                Win97TitleButton("_") {
                    // Minimizar (lleva a la pantalla de inicio del móvil)
                    val activity = context as? Activity
                    activity?.moveTaskToBack(true)
                }
                Win97TitleButton("□") {
                    // Maximizar (sin acción)
                }
                Win97TitleButton("×") {
                    // Cerrar aplicación
                    val activity = context as? Activity
                    activity?.finishAffinity()
                }
            }
        }
        // Contenido de la ventana
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Win97Gray)
                .padding(6.dp)
        ) {
            content()
        }
    }
}

@Composable
fun Win97TitleButton(symbol: String, onClick: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .padding(horizontal = 1.dp)
            .background(Win97Gray)
            .win97Border(isRaised = true)
            .clickable { onClick() }
            .padding(horizontal = 5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            color = Win97Black,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
