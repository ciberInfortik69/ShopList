package cib.erpipa.shoplist.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cib.erpipa.shoplist.ui.components.*
import cib.erpipa.shoplist.ui.theme.ShopListTheme
import cib.erpipa.shoplist.ui.theme.Win97Card
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.firestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pantalla de perfil de usuario e inicio/cierre de sesión con diseño Windows 95.
import cib.erpipa.shoplist.ui.theme.ShopListTheme
import com.google.firebase.auth.FirebaseUser

/**
 * Pantalla de perfil de usuario e inicio/cierre de sesión.
 */
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    currentUser: FirebaseUser? = null,
    onSignIn: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    var listCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentUser) {
        val uid = currentUser?.uid
        if (uid != null) {
            val db = Firebase.firestore
            db.collection("users").document(uid).collection("lists")
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        listCount = snapshot.size()
                    }
                }
        } else {
            listCount = 0
        }
    }

    val isGoogleUser = currentUser != null && !currentUser.isAnonymous

    Column(modifier = modifier.padding(16.dp)) {

        Win95Window(title = "User Profile.exe") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isGoogleUser) {
                    val user = currentUser
                    val initial = (user.displayName?.take(1)
                        ?: user.email?.take(1)
                        ?: "U").uppercase()

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Win95Navy),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initial,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = Win95White
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = user.displayName ?: "Usuario de Google",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Win95Black
                    )

                    Text(
                        text = user.email ?: "Sin correo registrado",
                        fontSize = 13.sp,
                        color = Win95DarkGray
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Win95DarkGray)
                    Spacer(modifier = Modifier.height(16.dp))

                    ProfileInfoRow(
                        label = "Estado de cuenta",
                        value = "Conectado con Google"
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    ProfileInfoRow(
                        label = "Listas creadas",
                        value = "$listCount"
                    )

                    user.metadata?.creationTimestamp?.let { timestamp ->
                        if (timestamp > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(timestamp))
                            ProfileInfoRow(
                                label = "Miembro desde",
                                value = dateStr
                            )
                        }
                    }

                } else {
                    Text(
                        text = "User Profile",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Win95Black
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Inicia sesión con tu cuenta de Google para sincronizar tus listas de compras y compartirlas con otros usuarios.",
                        fontSize = 13.sp,
                        color = Win95DarkGray
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Win95Button(
            onClick = { if (isGoogleUser) onSignOut() else onSignIn() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isGoogleUser) "Cerrar sesión" else "Iniciar sesión con Google",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Win95Black
            )
        }
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Win95DarkGray,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Win95Black
        )
    }
}

    Column(modifier = modifier.padding(16.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Perfil de Usuario",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (currentUser != null) {
                    Text(
                        text = "Correo: ${currentUser.email ?: "Sin correo"}",
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Estado: Sesión iniciada",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    Text(
                        text = "Estado: No has iniciado sesión",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { if (currentUser == null) onSignIn() else onSignOut() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (currentUser == null) "Iniciar sesión con Google" else "Cerrar sesión")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileScreenPreview() {
    ShopListTheme {
        ProfileScreen()
    }
}
}
