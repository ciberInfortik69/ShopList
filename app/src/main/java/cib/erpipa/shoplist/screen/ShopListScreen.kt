package cib.erpipa.shoplist.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cib.erpipa.shoplist.ui.components.*
import cib.erpipa.shoplist.ui.theme.ShopListTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.firestore

private data class ListEntry(
    val id: String,
    val name: String,
    val code: String = "",
    val isPublic: Boolean = false,
    val isFavorite: Boolean = false
)

@Composable
fun ShopListScreen(
    modifier: Modifier = Modifier,
    currentUser: FirebaseUser? = null,
    onOpenList: (listId: String, ownerId: String) -> Unit = { _, _ -> }
) {
    val isPreview = LocalInspectionMode.current
    val clipboard = LocalClipboardManager.current
    val lists = remember { mutableStateListOf<ListEntry>() }
    var showCreateDialog by remember { mutableStateOf(false) }
    var listName by remember { mutableStateOf("") }
    var createPublicList by remember { mutableStateOf(false) }
    var listToEdit by remember { mutableStateOf<ListEntry?>(null) }
    var editName by remember { mutableStateOf("") }
    var listToDelete by remember { mutableStateOf<ListEntry?>(null) }

    DisposableEffect(currentUser, isPreview) {
        if (isPreview || currentUser == null) {
            lists.clear()
            onDispose { }
        } else {
            val uid = currentUser.uid
            val listener = Firebase.firestore.collection("users")
                .document(uid)
                .collection("lists")
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        lists.clear()
                        snapshot.documents.forEach { document ->
                            lists.add(
                                ListEntry(
                                    id = document.id,
                                    name = document.getString("name") ?: "Lista sin nombre",
                                    code = document.getString("code") ?: "",
                                    isPublic = document.getBoolean("isPublic") ?: false,
                                    isFavorite = document.getBoolean("isFavorite") ?: false
                                )
                            )
                        }
                        lists.sortBy { it.name.lowercase() }
                    }
                }
            onDispose {
                listener.remove()
                lists.clear()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Win95Window(title = "ShopList - My Lists.exe") {
            Text(
                text = "Mis listas de la compra",
                modifier = Modifier.padding(8.dp),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Win95Black
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Win95Button(
            onClick = {
                listName = ""
                createPublicList = false
                showCreateDialog = true
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = currentUser != null && !isPreview
        ) {
            Text("+ Crear nueva lista", fontWeight = FontWeight.Bold, color = Win95Black)
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (currentUser == null) {
            Win95Card(modifier = Modifier.fillMaxWidth()) {
                Text("Inicia sesión para ver y crear tus listas.", color = Win95DarkGray)
            }
        } else if (lists.isEmpty()) {
            Win95Card(modifier = Modifier.fillMaxWidth()) {
                Text("Todavía no tienes ninguna lista.", color = Win95DarkGray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(lists, key = { it.id }) { list ->
                    Win95Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenList(list.id, currentUser.uid) }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = list.name,
                                    modifier = Modifier.weight(1f),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Win95Black
                                )
                                Text(if (list.isPublic) "🌐" else "🔒", fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Win95OutlinedButton(onClick = {
                                    Firebase.firestore.collection("users").document(currentUser.uid)
                                        .collection("lists").document(list.id)
                                        .update("isFavorite", !list.isFavorite)
                                }) {
                                    Text(if (list.isFavorite) "★" else "☆", color = Win95Black)
                                }
                            }

                            if (list.code.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Código:", color = Win95DarkGray, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = list.code,
                                        modifier = Modifier
                                            .weight(1f)
                                            .win95Sunken()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        color = Win95Black,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Win95OutlinedButton(onClick = {
                                        clipboard.setText(AnnotatedString(list.code))
                                    }) {
                                        Text("⧉", color = Win95Black, fontSize = 18.sp)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Estado: ${if (list.isPublic) "Pública" else "Privada"}",
                                    modifier = Modifier.weight(1f),
                                    color = Win95DarkGray,
                                    fontSize = 13.sp
                                )
                                Win95OutlinedButton(onClick = {
                                    editName = list.name
                                    listToEdit = list
                                }) {
                                    Text("✎", color = Win95Black, fontSize = 17.sp)
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Win95OutlinedButton(onClick = { listToDelete = list }) {
                                    Text("🗑", color = Color(0xFF800000), fontSize = 16.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        Win95Dialog(
            onDismissRequest = { showCreateDialog = false },
            title = "Crear lista",
            content = {
                Win95TextField(
                    value = listName,
                    onValueChange = { listName = it },
                    label = "Nombre de la lista"
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = createPublicList,
                        onCheckedChange = { createPublicList = it }
                    )
                    Text("Hacer pública", color = Win95Black)
                }
            },
            confirmButton = {
                Win95Button(onClick = {
                    val name = listName.trim()
                    val user = currentUser
                    if (name.isNotEmpty() && user != null && !isPreview) {
                        val now = System.currentTimeMillis()
                        val prefix = name.lowercase()
                            .replace(Regex("[^a-z0-9]+"), "")
                            .take(12)
                            .ifEmpty { "lista" }
                        val code = "$prefix#${(1000..9999).random()}"
                        Firebase.firestore.collection("users").document(user.uid)
                            .collection("lists")
                            .add(mapOf(
                                "name" to name,
                                "code" to code,
                                "ownerId" to user.uid,
                                "isPublic" to createPublicList,
                                "isFavorite" to false,
                                "createdAt" to now,
                                "updatedAt" to now
                            ))
                        listName = ""
                        showCreateDialog = false
                    }
                }, enabled = listName.isNotBlank()) {
                    Text("Crear", color = Win95Black)
                }
            },
            dismissButton = {
                Win95OutlinedButton(onClick = { showCreateDialog = false }) {
                    Text("Cancelar", color = Win95Black)
                }
            }
        )
    }

    listToEdit?.let { list ->
        Win95Dialog(
            onDismissRequest = { listToEdit = null },
            title = "Editar lista",
            content = {
                Win95TextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = "Nombre de la lista"
                )
            },
            confirmButton = {
                Win95Button(onClick = {
                    val name = editName.trim()
                    val user = currentUser
                    if (name.isNotEmpty() && user != null && !isPreview) {
                        Firebase.firestore.collection("users").document(user.uid)
                            .collection("lists").document(list.id)
                            .update("name", name, "updatedAt", System.currentTimeMillis())
                        listToEdit = null
                    }
                }, enabled = editName.isNotBlank()) {
                    Text("Guardar", color = Win95Black)
                }
            },
            dismissButton = {
                Win95OutlinedButton(onClick = { listToEdit = null }) {
                    Text("Cancelar", color = Win95Black)
                }
            }
        )
    }

    listToDelete?.let { list ->
        Win95Dialog(
            onDismissRequest = { listToDelete = null },
            title = "Eliminar lista",
            content = {
                Text("¿Quieres eliminar la lista \"${list.name}\"? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                Win95Button(onClick = {
                    val user = currentUser
                    if (user != null && !isPreview) {
                        Firebase.firestore.collection("users").document(user.uid)
                            .collection("lists").document(list.id).delete()
                        listToDelete = null
                    }
                }) {
                    Text("Eliminar", color = Color(0xFF800000))
                }
            },
            dismissButton = {
                Win95OutlinedButton(onClick = { listToDelete = null }) {
                    Text("Cancelar", color = Win95Black)
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ShopListScreenPreview() {
    ShopListTheme {
        ShopListScreen()
    }
}
