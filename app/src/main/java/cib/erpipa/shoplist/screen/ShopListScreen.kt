package cib.erpipa.shoplist.screen

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle.Companion.Italic
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cib.erpipa.shoplist.ui.components.*
import cib.erpipa.shoplist.ui.theme.ShopListTheme
import cib.erpipa.shoplist.ui.theme.Win97Card
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore

private const val TAG = "ShopListScreen"

private data class ListEntry(
    val id: String,
    val name: String,
    val code: String = "",
    val isPublic: Boolean = false,
    val isFavorite: Boolean = false,
    val ownerId: String = ""
)

private data class JoinRequestEntry(
    val requestId: String,
    val listId: String,
    val listName: String,
    val ownerId: String,
    val userId: String,
    val userName: String,
    val userEmail: String
)

@Composable
fun ShopListScreen(
    modifier: Modifier = Modifier,
    currentUser: FirebaseUser? = null,
    onOpenList: (listId: String, ownerId: String) -> Unit = { _, _ -> }
) {
    val isPreview = LocalInspectionMode.current

    val lists = remember { mutableStateListOf<ListEntry>() }

    var showDialog by remember { mutableStateOf(false) }
    var listName by remember { mutableStateOf("") }
    var isPublicChecked by remember { mutableStateOf(false) }
    var isCreating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var listToRename by remember { mutableStateOf<ListEntry?>(null) }
    var renameText by remember { mutableStateOf("") }
    var listToDelete by remember { mutableStateOf<ListEntry?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResult by remember { mutableStateOf<ListEntry?>(null) }
    var searchError by remember { mutableStateOf<String?>(null) }

    var showJoinRequestDialog by remember { mutableStateOf<ListEntry?>(null) }
    var isRequestingAccess by remember { mutableStateOf(false) }

    val pendingRequests = remember { mutableStateListOf<JoinRequestEntry>() }
    var showRequestsDialog by remember { mutableStateOf(false) }

    DisposableEffect(currentUser, lists.size, isPreview) {
        if (isPreview || currentUser == null) {
            pendingRequests.clear()
            onDispose { }
        } else {
            val db = Firebase.firestore
            val uid = currentUser.uid
            val requestListeners = mutableMapOf<String, ListenerRegistration>()
            val ownedLists = lists.filter { it.ownerId == uid }

            ownedLists.forEach { ownedList ->
                val listener = db.collection("users")
                    .document(uid)
                    .collection("lists")
                    .document(ownedList.id)
                    .collection("joinRequests")
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            Log.e(TAG, "Error al escuchar solicitudes de acceso para ${ownedList.id}", error)
                            return@addSnapshotListener
                        }
                        if (snapshot != null) {
                            pendingRequests.removeAll { it.listId == ownedList.id }
                            snapshot.documents.forEach { doc ->
                                pendingRequests.add(
                                    JoinRequestEntry(
                                        requestId = doc.id,
                                        listId = ownedList.id,
                                        listName = ownedList.name,
                                        ownerId = uid,
                                        userId = doc.getString("userId") ?: doc.id,
                                        userName = doc.getString("userName") ?: "Usuario",
                                        userEmail = doc.getString("userEmail") ?: ""
                                    )
                                )
                            }
                        }
                    }
                requestListeners[ownedList.id] = listener
            }

            onDispose {
                requestListeners.values.forEach { it.remove() }
                requestListeners.clear()
            }
        }
    }

    DisposableEffect(currentUser, isPreview) {
        if (isPreview) {
            lists.clear()
            onDispose { }
        } else {
            val db = Firebase.firestore
            val uid = currentUser?.uid ?: "local_user"
            val listListeners = mutableMapOf<String, ListenerRegistration>()

            val userListsListener = db.collection("users")
                .document(uid)
                .collection("lists")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e(TAG, "Error al obtener las listas del usuario", error)
                        errorMessage = "No se han podido cargar tus listas."
                        return@addSnapshotListener
                    }

                    if (snapshot != null) {
                        lists.removeAll { it.ownerId == uid }
                        snapshot.documents.forEach { doc ->
                            lists.add(
                                ListEntry(
                                    id = doc.id,
                                    name = doc.getString("name") ?: "Lista sin nombre",
                                    code = doc.getString("code") ?: "",
                                    isPublic = doc.getBoolean("isPublic") ?: false,
                                    isFavorite = doc.getBoolean("isFavorite") ?: false,
                                    ownerId = doc.getString("ownerId") ?: uid
                                )
                            )
                        }
                        val distinctLists = lists.distinctBy { it.name.lowercase().trim() }
                        lists.clear()
                        lists.addAll(distinctLists)
                        lists.sortBy { it.name.lowercase() }
                    }
                }

            val membershipListener = db.collection("users")
                .document(uid)
                .collection("memberships")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e(TAG, "Error al obtener las membresías compartidas", error)
                        return@addSnapshotListener
                    }

                    if (snapshot == null) return@addSnapshotListener

                    val sharedMemberships = snapshot.documents.mapNotNull { doc ->
                        val ownerId = doc.getString("ownerId") ?: ""
                        if (ownerId.isNotBlank() && ownerId != uid) {
                            Pair(doc.id, ownerId)
                        } else null
                    }.toSet()

                    val activeKeys = sharedMemberships.map { it.first }.toSet()
                    val removedKeys = listListeners.keys - activeKeys

                    removedKeys.forEach { key ->
                        listListeners.remove(key)?.remove()
                        lists.removeAll { it.id == key }
                    }

                    sharedMemberships.forEach { (listId, ownerId) ->
                        if (!listListeners.containsKey(listId)) {
                            val listener = db.collection("users")
                                .document(ownerId)
                                .collection("lists")
                                .document(listId)
                                .addSnapshotListener { listSnapshot, listError ->
                                    if (listError != null || listSnapshot == null || !listSnapshot.exists()) {
                                        lists.removeAll { it.id == listId }
                                        return@addSnapshotListener
                                    }

                                    val entry = ListEntry(
                                        id = listSnapshot.id,
                                        name = listSnapshot.getString("name") ?: "Lista sin nombre",
                                        code = listSnapshot.getString("code") ?: "",
                                        isPublic = listSnapshot.getBoolean("isPublic") ?: false,
                                        isFavorite = listSnapshot.getBoolean("isFavorite") ?: false,
                                        ownerId = ownerId
                                    )

                                    lists.removeAll { it.id == listId }
                                    lists.add(entry)
                                    val distinctLists = lists.distinctBy { it.name.lowercase().trim() }
                                    lists.clear()
                                    lists.addAll(distinctLists)
                                    lists.sortBy { it.name.lowercase() }
                                }

                            listListeners[listId] = listener
                        }
                    }
                }

            onDispose {
                userListsListener.remove()
                membershipListener.remove()
                listListeners.values.forEach { it.remove() }
                listListeners.clear()
                lists.clear()
            }
        }
    }

    val canUsePublicFeatures = currentUser != null && !currentUser.isAnonymous

    Column(
        modifier = modifier.padding(16.dp)
    ) {
        Win95Window(title = "ShopList - My Lists.exe") {
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = "ShopList Manager",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Win95Black
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (currentUser != null) {
            Win95Card {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(
                        text = "Buscar lista por código",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Win95Black
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (!canUsePublicFeatures) {
                        Text(
                            text = "Inicia sesión con tu cuenta de Google para buscar y unirte a listas compartidas.",
                            fontSize = 12.sp,
                            color = Win95DarkGray
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Win95TextField(
                                value = searchQuery,
                                onValueChange = {
                                    searchQuery = it
                                    searchError = null
                                },
                                label = "",
                                modifier = Modifier.weight(1f),
                                enabled = !isSearching
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Win95Button(
                                onClick = {
                                    val codeToSearch = searchQuery.trim()
                                    if (codeToSearch.isNotBlank() && !isPreview) {
                                        isSearching = true
                                        searchError = null
                                        searchResult = null

                                        Firebase.firestore.collectionGroup("lists")
                                            .whereEqualTo("code", codeToSearch)
                                            .get()
                                            .addOnSuccessListener { snapshot ->
                                                isSearching = false
                                                val doc = snapshot.documents.firstOrNull()
                                                if (doc != null && doc.exists()) {
                                                    val ownerId = doc.getString("ownerId")
                                                        ?: doc.reference.parent.parent?.id
                                                        ?: ""

                                                    searchResult = ListEntry(
                                                        id = doc.id,
                                                        name = doc.getString("name") ?: "Lista",
                                                        code = doc.getString("code") ?: "",
                                                        isPublic = doc.getBoolean("isPublic") ?: false,
                                                        isFavorite = doc.getBoolean("isFavorite") ?: false,
                                                        ownerId = ownerId
                                                    )
                                                } else {
                                                    searchError = "No se encontró ninguna lista con el código '$codeToSearch'."
                                                }
                                            }
                                            .addOnFailureListener { error ->
                                                isSearching = false
                                                searchError = "Error al buscar: ${error.localizedMessage}"
                                            }
                                    }
                                },
                                enabled = searchQuery.isNotBlank() && !isSearching
                            ) {
                                Text(if (isSearching) "..." else "Buscar", color = Win95Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    searchError?.let { err ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = err, color = Color(0xFF800000), fontSize = 13.sp)
                    }

                    searchResult?.let { result ->
                        Spacer(modifier = Modifier.height(8.dp))
                        val isMyList = lists.any { it.id == result.id }
                        Win95Card {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isMyList || result.isPublic) {
                                            onOpenList(result.id, result.ownerId)
                                        } else {
                                            showJoinRequestDialog = result
                                        }
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = result.name.toTitleCase(), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Win95Black)
                                    if (result.code.isNotBlank()) {
                                        Text(text = "Código: ${result.code}", fontSize = 12.sp, color = Win95DarkGray)
                                    }
                                    Text(
                                        text = if (result.isPublic) "Pública" else "Privada",
                                        fontSize = 11.sp,
                                        color = if (result.isPublic) Win95Navy else Win95DarkGray
                                    )
                                }
                                Text(
                                    text = if (isMyList) "Abrir" else if (result.isPublic) "Ver" else "Solicitar",
                                    color = Win95Navy,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            if (pendingRequests.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Win95Button(
                    onClick = { showRequestsDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Solicitudes de acceso pendientes (${pendingRequests.size})", fontWeight = FontWeight.Bold, color = Win95Black)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Win95Card {
            Column(
                modifier = Modifier.padding(8.dp)
            ) {
                Win95Button(
                    onClick = {
                        listName = ""
                        isPublicChecked = false
                        errorMessage = null
                        showDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isCreating && !isPreview
                ) {
                    Text("+ Crear nueva lista", fontWeight = FontWeight.Bold, color = Win95Black)
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (lists.isEmpty()) {
                    Text("Todavía no tienes ninguna lista.", fontSize = 13.sp, color = Win95DarkGray)
                }

                lists.forEach { list ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Win95Card {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                        ) {
                            // Top: Prominent list name, Favorite toggle icon (★/☆) on top right, privacy status icon
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = list.name.toTitleCase(),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Win95Black,
                                    modifier = Modifier.weight(1f)
                                )

                                Text(
                                    text = if (list.isPublic) "🌐" else "🔒",
                                    fontSize = 16.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )

                                Win95OutlinedButton(
                                    onClick = {
                                        if (!isPreview) {
                                            Firebase.firestore.collection("users")
                                                .document(list.ownerId)
                                                .collection("lists")
                                                .document(list.id)
                                                .update("isFavorite", !list.isFavorite)
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (list.isFavorite) "★" else "☆",
                                        fontSize = 16.sp,
                                        color = Color(0xFF806000),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Middle: Code label, full readable code with high contrast, and Copy Code button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Código:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Win95DarkGray
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(Win95White)
                                        .win95Sunken()
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = list.code.ifBlank { "N/A" },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Win95Black
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                val clipboardManager = LocalClipboardManager.current
                                Win95OutlinedButton(
                                    onClick = {
                                        if (list.code.isNotBlank()) {
                                            clipboardManager.setText(AnnotatedString(list.code))
                                        }
                                    },
                                    enabled = list.code.isNotBlank()
                                ) {
                                    Text("Copiar", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Win95Black)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Bottom: Status indicator (public/private/shared), Edit button, Delete button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val isSharedWithMe = currentUser != null && list.ownerId != currentUser.uid
                                val statusText = when {
                                    isSharedWithMe -> "Estado: Compartida"
                                    list.isPublic -> "Estado: Pública"
                                    else -> "Estado: Privada"
                                }
                                Text(
                                    text = statusText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Win95DarkGray,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            onOpenList(list.id, list.ownerId)
                                        }
                                )

                                Win95OutlinedButton(
                                    onClick = {
                                        onOpenList(list.id, list.ownerId)
                                    }
                                ) {
                                    Text("Abrir", fontSize = 12.sp, color = Win95Navy, fontWeight = FontWeight.Bold)
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                Win95OutlinedButton(
                                    onClick = {
                                        renameText = list.name
                                        listToRename = list
                                    },
                                    enabled = !isSharedWithMe
                                ) {
                                    Text("Editar", fontSize = 12.sp, color = Win95Black)
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                Win95OutlinedButton(
                                    onClick = {
                                        listToDelete = list
                                    }
                                ) {
                                    Text("Eliminar", fontSize = 12.sp, color = Color(0xFF800000), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                errorMessage?.let { message ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = message, color = Color(0xFF800000), fontSize = 13.sp)
                }
import cib.erpipa.shoplist.ui.theme.ShopListTheme

/**
 * Pantalla principal que muestra y permite crear listas de compras.
 */
@Composable
fun ShopListScreen(
    modifier: Modifier = Modifier
) {
    var lists by remember {
        mutableStateOf(listOf<String>())
    }

    var showDialog by remember {
        mutableStateOf(false)
    }

    var listName by remember {
        mutableStateOf("")
    }

    Column(modifier = modifier.padding(16.dp)) {

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "List of lists",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    fontStyle = Italic
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = " Listas creadas:",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                fontStyle = Italic
            )
        }

        Spacer(modifier = Modifier.height(25.dp))

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Button(
                    onClick = {
                        listName = ""
                        showDialog = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Crear nunytyeva lista")
                }

                Spacer(modifier = Modifier.height(16.dp))

                lists.forEach { name ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        onClick = {
                            // Evento al tocar una lista
                        }
                    ) {
                        Text(
                            text = name,
                            modifier = Modifier.padding(16.dp),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        Win95Dialog(
            onDismissRequest = { if (!isCreating) showDialog = false },
            title = "Nueva lista",
            content = {
                Win95TextField(
                    value = listName,
                    onValueChange = { listName = it },
                    label = "Nombre de la lista",
                    singleLine = true,
                    enabled = !isCreating
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isPublicChecked && canUsePublicFeatures,
                        onCheckedChange = { isPublicChecked = it },
                        enabled = !isCreating && canUsePublicFeatures
                    )
                    Text(
                        text = "Hacer pública (solo lectura)",
                        fontSize = 13.sp,
                        color = Win95Black
                    )
                }

                if (!canUsePublicFeatures) {
                    Text(
                        text = "Inicia sesión con Google para crear listas públicas.",
                        fontSize = 11.sp,
                        color = Win95DarkGray
                    )
                }
            },
            confirmButton = {
                Win95Button(
                    onClick = {
                        val trimmedName = listName.trim()
                        if (trimmedName.isNotBlank() && !isCreating && !isPreview) {
                            isCreating = true
                            errorMessage = null

                            val db = Firebase.firestore
                            val uid = currentUser?.uid ?: "local_user"
                            val timestamp = System.currentTimeMillis()

                            val cleanName = trimmedName.lowercase().replace("\\s+".toRegex(), "")
                            val randomCode = (1000..9999).random()
                            val generatedCode = "$cleanName#$randomCode"
                            val finalIsPublic = isPublicChecked && canUsePublicFeatures

                            val listReference = db.collection("users")
                                .document(uid)
                                .collection("lists")
                                .document()

                            val membershipReference = db.collection("users")
                                .document(uid)
                                .collection("memberships")
                                .document(listReference.id)

                            val batch = db.batch()
                            batch.set(
                                listReference,
                                mapOf(
                                    "name" to trimmedName,
                                    "code" to generatedCode,
                                    "isPublic" to finalIsPublic,
                                    "isFavorite" to false,
                                    "ownerId" to uid,
                                    "createdAt" to timestamp,
                                    "updatedAt" to timestamp,
                                    "products" to emptyList<Map<String, Any>>()
                                )
                            )
                            batch.set(
                                membershipReference,
                                mapOf(
                                    "listId" to listReference.id,
                                    "ownerId" to uid,
                                    "role" to "owner",
                                    "joinedAt" to timestamp
                                )
                            )

                            batch.commit()
                                .addOnSuccessListener {
                                    showDialog = false
                                    listName = ""
                                    isPublicChecked = false
                                    isCreating = false
                                }
                                .addOnFailureListener { error ->
                                    Log.e(TAG, "Error al crear la lista", error)
                                    errorMessage = "No se ha podido crear la lista."
                                    isCreating = false
                                }
                        }
                    },
                    enabled = listName.isNotBlank() && !isCreating
                ) {
                    Text(if (isCreating) "Creando..." else "Crear", color = Win95Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Win95Button(onClick = { if (!isCreating) showDialog = false }) {
                    Text("Cancelar", color = Win95Black)
                }
            }
        )
    }

    listToRename?.let { targetList ->
        Win95Dialog(
            onDismissRequest = { listToRename = null },
            title = "Renombrar lista",
            content = {
                Win95TextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = "Nuevo nombre",
        AlertDialog(
            onDismissRequest = {
                showDialog = false
            },
            title = {
                Text("Nueva lista")
            },
            text = {
                OutlinedTextField(
                    value = listName,
                    onValueChange = {
                        listName = it
                    },
                    label = {
                        Text("Nombre de la lista")
                    },
                    singleLine = true
                )
            },
            confirmButton = {
                Win95Button(
                    onClick = {
                        val trimmed = renameText.trim()
                        if (trimmed.isNotBlank()) {
                            if (!isPreview) {
                                Firebase.firestore.collection("users")
                                    .document(targetList.ownerId)
                                    .collection("lists")
                                    .document(targetList.id)
                                    .update(
                                        mapOf(
                                            "name" to trimmed,
                                            "updatedAt" to System.currentTimeMillis()
                                        )
                                    )
                                    .addOnFailureListener { error ->
                                        Log.e(TAG, "Error al renombrar", error)
                                    }
                            }
                            listToRename = null
                        }
                    },
                    enabled = renameText.isNotBlank()
                ) {
                    Text("Guardar", color = Win95Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Win95Button(onClick = { listToRename = null }) {
                    Text("Cancelar", color = Win95Black)
                }
            }
        )
    }

    listToDelete?.let { targetList ->
        Win95Dialog(
            onDismissRequest = { listToDelete = null },
            title = "Eliminar lista",
            content = {
                Text("¿Estás seguro de eliminar \"${targetList.name.toTitleCase()}\"?", fontSize = 13.sp, color = Win95Black)
            },
            confirmButton = {
                Win95Button(
                    onClick = {
                        if (!isPreview) {
                            val db = Firebase.firestore
                            val uid = currentUser?.uid ?: "local_user"
                            val batch = db.batch()
                            val membershipRef = db.collection("users")
                                .document(uid)
                                .collection("memberships")
                                .document(targetList.id)
                            batch.delete(membershipRef)

                            if (targetList.ownerId == user.uid) {
                                val listRef = db.collection("users")
                                    .document(user.uid)
                                    .collection("lists")
                                    .document(targetList.id)
                                batch.delete(listRef)
                            }
                            batch.commit()
                        }
                        listToDelete = null
                    }
                ) {
                    Text("Eliminar", color = Color(0xFF800000), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Win95Button(onClick = { listToDelete = null }) {
                    Text("Cancelar", color = Win95Black)
                }
            }
        )
    }

    showJoinRequestDialog?.let { targetList ->
        Win95Dialog(
            onDismissRequest = { if (!isRequestingAccess) showJoinRequestDialog = null },
            title = "Solicitar acceso",
            content = {
                Text("La lista \"${targetList.name.toTitleCase()}\" es privada. ¿Enviar solicitud al propietario?", fontSize = 13.sp, color = Win95Black)
            },
            confirmButton = {
                Win95Button(
                    onClick = {
                        val user = currentUser
                        if (user != null && !isPreview) {
                            isRequestingAccess = true
                            val reqRef = Firebase.firestore
                                .collection("users")
                                .document(targetList.ownerId)
                                .collection("lists")
                                .document(targetList.id)
                                .collection("joinRequests")
                                .document(user.uid)

                            reqRef.set(
                                mapOf(
                                    "userId" to user.uid,
                                    "userName" to (user.displayName ?: user.email ?: "Usuario"),
                                    "userEmail" to (user.email ?: ""),
                                    "requestedAt" to System.currentTimeMillis()
                                )
                            )
                                .addOnSuccessListener {
                                    isRequestingAccess = false
                                    showJoinRequestDialog = null
                                }
                                .addOnFailureListener {
                                    isRequestingAccess = false
                                }
                        }
                    },
                    enabled = !isRequestingAccess
                ) {
                    Text(if (isRequestingAccess) "Enviando..." else "Solicitar", color = Win95Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Win95Button(onClick = { showJoinRequestDialog = null }, enabled = !isRequestingAccess) {
                    Text("Cancelar", color = Win95Black)
                }
            }
        )
    }

    if (showRequestsDialog) {
        Win95Dialog(
            onDismissRequest = { showRequestsDialog = false },
            title = "Solicitudes pendientes",
            content = {
                if (pendingRequests.isEmpty()) {
                    Text("No hay solicitudes pendientes.", fontSize = 13.sp, color = Win95DarkGray)
                } else {
                    pendingRequests.forEach { req ->
                        Win95Card {
                            Column(modifier = Modifier.padding(6.dp)) {
                                Text(text = "${req.userName} (${req.userEmail})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Win95Black)
                                Text(text = "Lista: ${req.listName.toTitleCase()}", fontSize = 11.sp, color = Win95DarkGray)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Win95OutlinedButton(
                                        onClick = {
                                            if (!isPreview) {
                                                val db = Firebase.firestore
                                                val batch = db.batch()
                                                val timestamp = System.currentTimeMillis()

                                                val memberRef = db.collection("users")
                                                    .document(req.ownerId)
                                                    .collection("lists")
                                                    .document(req.listId)
                                                    .collection("members")
                                                    .document(req.userId)
                                                batch.set(memberRef, mapOf("role" to "editor", "joinedAt" to timestamp))

                                                val membershipRef = db.collection("users")
                                                    .document(req.userId)
                                                    .collection("memberships")
                                                    .document(req.listId)
                                                batch.set(membershipRef, mapOf("listId" to req.listId, "ownerId" to req.ownerId, "role" to "editor", "joinedAt" to timestamp))

                                                val reqRef = db.collection("users")
                                                    .document(req.ownerId)
                                                    .collection("lists")
                                                    .document(req.listId)
                                                    .collection("joinRequests")
                                                    .document(req.userId)
                                                batch.delete(reqRef)
                                                batch.commit()
                                            }
                                        }
                                    ) {
                                        Text("Aceptar", fontSize = 11.sp, color = Win95Black, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Win95OutlinedButton(
                                        onClick = {
                                            if (!isPreview) {
                                                Firebase.firestore
                                                    .collection("users")
                                                    .document(req.ownerId)
                                                    .collection("lists")
                                                    .document(req.listId)
                                                    .collection("joinRequests")
                                                    .document(req.userId)
                                                    .delete()
                                            }
                                        }
                                    ) {
                                        Text("Rechazar", fontSize = 11.sp, color = Color(0xFF800000), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Win95Button(onClick = { showRequestsDialog = false }) {
                    Text("Cerrar", color = Win95Black)
                TextButton(
                    onClick = {
                        if (listName.isNotBlank()) {
                            lists = lists + listName.trim()
                            showDialog = false
                        }
                    },
                    enabled = listName.isNotBlank()
                ) {
                    Text("Crear")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDialog = false
                    }
                ) {
                    Text("Cancelar")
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
}
