package cib.erpipa.shoplist.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.firestore

@Composable
fun FavoritesScreen(
    modifier: Modifier = Modifier,
    currentUser: FirebaseUser? = null,
    onOpenList: (String, String) -> Unit = { _, _ -> }
) {
    val isPreview = LocalInspectionMode.current
    val favoriteLists = remember { mutableStateListOf<FavoriteListEntry>() }

    DisposableEffect(currentUser, isPreview) {
        if (isPreview || currentUser == null) {
            favoriteLists.clear()
            onDispose { }
        } else {
            val db = Firebase.firestore
            val uid = currentUser.uid

            val listener = db.collection("users")
                .document(uid)
                .collection("lists")
                .whereEqualTo("isFavorite", true)
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        favoriteLists.clear()
                        snapshot.documents.forEach { doc ->
                            favoriteLists.add(
                                FavoriteListEntry(
                                    id = doc.id,
                                    name = doc.getString("name") ?: "Lista",
                                    code = doc.getString("code") ?: "",
                                    isPublic = doc.getBoolean("isPublic") ?: false,
                                    ownerId = doc.getString("ownerId") ?: uid
                                )
                            )
                        }
                        favoriteLists.sortBy { it.name.lowercase() }
                    }
                }

            onDispose {
                listener.remove()
                favoriteLists.clear()
            }
        }
    }

    Column(modifier = modifier.padding(16.dp)) {
        Win95Window(title = "Favorites.exe") {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Listas Favoritas",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Win95Black
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Accede rápidamente a tus listas marcadas con estrella (★).",
                    fontSize = 14.sp,
                    color = Win95DarkGray
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (currentUser == null) {
            Win95Card {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Inicia sesión para ver tus listas favoritas.",
                        fontSize = 13.sp,
                        color = Win95DarkGray
                    )
                }
            }
        } else if (favoriteLists.isEmpty()) {
            Win95Card {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "No tienes ninguna lista marcada como favorita. Marca una lista con la estrella (★) en la pantalla de listas.",
                        fontSize = 13.sp,
                        color = Win95DarkGray
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(favoriteLists, key = { it.id }) { list ->
                    Win95Card {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Win95OutlinedButton(
                                onClick = {
                                    if (!isPreview) {
                                        Firebase.firestore.collection("users")
                                            .document(list.ownerId)
                                            .collection("lists")
                                            .document(list.id)
                                            .update("isFavorite", false)
                                    }
                                }
                            ) {
                                Text(
                                    text = "★",
                                    fontSize = 16.sp,
                                    color = Color(0xFF806000),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = list.name.toTitleCase(),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Win95Black
                                )
                                if (list.code.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Código:",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Win95DarkGray
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .background(Win95White)
                                                .win95Sunken()
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = list.code,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Win95Black
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Win95Button(
                                onClick = {
                                    onOpenList(list.id, list.ownerId)
                                }
                            ) {
                                Text(
                                    text = "Abrir",
                                    color = Win95Black,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class FavoriteListEntry(
    val id: String,
    val name: String,
    val code: String,
    val isPublic: Boolean,
    val ownerId: String
)

import cib.erpipa.shoplist.ui.theme.ShopListTheme

/**
 * Pantalla para mostrar las listas de compras marcadas como favoritas.
 */
@Composable
fun FavoritesScreen(
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(16.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Listas Favoritas",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Aquí aparecerán tus listas guardadas como favoritas.",
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun FavoritesScreenPreview() {
    ShopListTheme {
        FavoritesScreen()
    }
}
}
