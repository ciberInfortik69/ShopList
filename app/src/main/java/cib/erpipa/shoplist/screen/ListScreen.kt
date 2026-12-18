package cib.erpipa.shoplist.screen

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cib.erpipa.shoplist.model.ShoppingCategories
import cib.erpipa.shoplist.model.ShoppingItem
import cib.erpipa.shoplist.model.ShoppingUnits
import cib.erpipa.shoplist.model.detectCategory
import cib.erpipa.shoplist.ui.components.*
import cib.erpipa.shoplist.ui.theme.ShopListTheme
import cib.erpipa.shoplist.ui.theme.Win97Gray
import cib.erpipa.shoplist.ui.theme.win97Border
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore
import java.util.Locale

private const val TAG = "ListScreen"

private data class ShoppingItemEntry(
    val index: Int,
    val item: ShoppingItem
)

private data class ProductTemplate(
    val name: String,
    val unit: String,
    val unitPrice: Double,
    val category: String,
    val quantity: Double
)

private fun formatEur(amount: Double): String {
    return String.format(Locale.forLanguageTag("es-ES"), "%.2f €", amount)
}

private fun String.toTitleCase(): String {
    return this.split(" ").joinToString(" ") { word ->
        if (word.isNotBlank()) {
            word.lowercase().replaceFirstChar { it.uppercaseChar() }
        } else ""
    }
}

private fun parseLocalizedDouble(input: String, defaultVal: Double = 0.0): Double {
    if (input.isBlank()) return defaultVal
    val cleaned = input.trim().replace("€", "").trim()
    val parsed = when {
        cleaned.contains(",") && cleaned.contains(".") -> {
            val lastComma = cleaned.lastIndexOf(',')
            val lastDot = cleaned.lastIndexOf('.')
            if (lastComma > lastDot) {
                cleaned.replace(".", "").replace(',', '.').toDoubleOrNull()
            } else {
                cleaned.replace(",", "").toDoubleOrNull()
            }
        }
        cleaned.contains(",") -> {
            cleaned.replace(',', '.').toDoubleOrNull()
        }
        else -> {
            cleaned.toDoubleOrNull()
        }
    }
    return parsed ?: defaultVal
}

@Composable
fun ListScreen(
    listId: String,
    ownerId: String = "",
    currentUser: FirebaseUser?,
    onBack: () -> Unit = {}
) {
    val shoppingItems = remember(listId) {
        mutableStateListOf<ShoppingItemEntry>()
    }

    var rawProductsList by remember {
        mutableStateOf<List<Map<String, Any>>>(emptyList())
    }

    var listName by remember {
        mutableStateOf("Lista de la compra")
    }

    var listBudget by remember {
        mutableDoubleStateOf(0.0)
    }

    var isFavoriteState by remember {
        mutableStateOf(false)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    var isMember by remember {
        mutableStateOf(false)
    }

    var isOwner by remember {
        mutableStateOf(false)
    }

    var isPublicList by remember {
        mutableStateOf(false)
    }

    val productTemplates = remember { mutableStateMapOf<String, ProductTemplate>() }

    var showProductDialog by remember { mutableStateOf(false) }
    var editingItemIndex by remember { mutableStateOf<Int?>(null) }
    var productNameInput by remember { mutableStateOf("") }
    var quantityInput by remember { mutableStateOf("1.0") }
    var unitInput by remember { mutableStateOf("unidades") }
    var unitPriceInput by remember { mutableStateOf("0.0") }
    var categoryInput by remember { mutableStateOf("Otros") }
    var isCategoryManual by remember { mutableStateOf(false) }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var budgetInput by remember { mutableStateOf("") }

    var unitExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }

    val isPreview = LocalInspectionMode.current
    val isGoogleUser = currentUser != null && !currentUser.isAnonymous

    val canEdit = if (!isGoogleUser) {
        true
    } else {
        isOwner || isMember
    }

    DisposableEffect(currentUser, ownerId, isPreview) {
        if (isPreview || currentUser == null) {
            onDispose { }
        } else {
            val db = Firebase.firestore
            val targetOwnerId = if (ownerId.isNotBlank()) ownerId else currentUser.uid

            val histListener = db.collection("users")
                .document(targetOwnerId)
                .collection("lists")
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        snapshot.documents.forEach { doc ->
                            @Suppress("UNCHECKED_CAST")
                            val prods = doc.get("products") as? List<Map<String, Any>> ?: emptyList()
                            prods.forEach { map ->
                                val name = (map["name"] as? String ?: "").trim()
                                if (name.isNotBlank()) {
                                    val key = name.lowercase()
                                    productTemplates[key] = ProductTemplate(
                                        name = name,
                                        unit = map["unit"] as? String ?: "unidades",
                                        unitPrice = (map["unitPrice"] as? Number)?.toDouble() ?: 0.0,
                                        category = map["category"] as? String ?: "Otros",
                                        quantity = (map["quantity"] as? Number)?.toDouble() ?: 1.0
                                    )
                                }
                            }
                        }
                    }
                }

            onDispose {
                histListener.remove()
            }
        }
    }

    DisposableEffect(listId, ownerId, currentUser, isPreview) {
        if (isPreview || listId.isBlank()) {
            shoppingItems.clear()
            onDispose { }
        } else {
            val db = Firebase.firestore
            val currentUid = currentUser?.uid ?: ""
            val targetOwnerId = if (ownerId.isNotBlank()) ownerId else currentUid

            val listReference = db.collection("users")
                .document(targetOwnerId)
                .collection("lists")
                .document(listId)

            var memberListener: ListenerRegistration? = null
            if (currentUid.isNotBlank() && currentUid != targetOwnerId) {
                memberListener = listReference
                    .collection("members")
                    .document(currentUid)
                    .addSnapshotListener { memDoc, _ ->
                        isMember = memDoc != null && memDoc.exists()
                    }
            } else {
                isOwner = true
            }

            val listListener = listReference.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Error al obtener la lista", error)
                    errorMessage = "No se ha podido cargar la lista."
                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    listName = snapshot.getString("name") ?: "Lista de la compra"
                    listCode = snapshot.getString("code") ?: ""
                    isPublicList = snapshot.getBoolean("isPublic") ?: false
                    isFavoriteState = snapshot.getBoolean("isFavorite") ?: false
                    listBudget = (snapshot.get("budget") as? Number)?.toDouble() ?: 0.0
                    val docOwnerId = snapshot.getString("ownerId") ?: targetOwnerId
                    if (currentUser?.uid == docOwnerId) {
                        isOwner = true
                    }

                    @Suppress("UNCHECKED_CAST")
                    val productsRaw = snapshot.get("products") as? List<Map<String, Any>> ?: emptyList()
                    rawProductsList = productsRaw

                    shoppingItems.clear()

                    productsRaw.forEachIndexed { idx, map ->
                        val item = ShoppingItem(
                            name = map["name"] as? String ?: "",
                            bought = map["bought"] as? Boolean ?: false,
                            important = map["important"] as? Boolean ?: false,
                            createdBy = map["createdBy"] as? String ?: "",
                            createdAt = (map["createdAt"] as? Number)?.toLong() ?: 0L,
                            updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: 0L,
                            quantity = (map["quantity"] as? Number)?.toDouble() ?: 1.0,
                            unit = map["unit"] as? String ?: "unidades",
                            unitPrice = (map["unitPrice"] as? Number)?.toDouble() ?: 0.0,
                            category = map["category"] as? String ?: "Otros"
                        )

                        shoppingItems.add(
                            ShoppingItemEntry(
                                index = idx,
                                item = item
                            )
                        )
                    }
                }
            }

            onDispose {
                memberListener?.remove()
                listListener.remove()
                shoppingItems.clear()
            }
        }
    }

    val totalEstimatedCost = shoppingItems.sumOf { it.item.quantity * it.item.unitPrice }
    val totalBoughtCost = shoppingItems.sumOf { if (it.item.bought) it.item.quantity * it.item.unitPrice else 0.0 }
    val remainingBudget = listBudget - totalEstimatedCost
    val isBudgetExceeded = listBudget > 0.0 && totalEstimatedCost > listBudget

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Win95Window(title = "${listName.toTitleCase()}.exe") {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Win95OutlinedButton(onClick = onBack) {
                        Text("Volver", fontSize = 12.sp, color = Win95Black, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = listName.toTitleCase(),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Win95Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Win95OutlinedButton(
                        onClick = {
                            val targetOwnerId = if (ownerId.isNotBlank()) ownerId else (currentUser?.uid ?: "local_user")
                            if (!isPreview && targetOwnerId.isNotBlank()) {
                                val newFavorite = !isFavoriteState
                                Firebase.firestore
                                    .collection("users")
                                    .document(targetOwnerId)
                                    .collection("lists")
                                    .document(listId)
                                    .update("isFavorite", newFavorite)
                            }
                        }
                    ) {
                        Text(
                            text = if (isFavoriteState) "★" else "☆",
                            fontSize = 14.sp,
                            color = Color(0xFF806000),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (canEdit) {
                        Win95Button(
                            onClick = {
                                budgetInput = if (listBudget > 0.0) listBudget.toString() else ""
                                showBudgetDialog = true
                            }
                        ) {
                            Text(
                                text = if (listBudget > 0.0) formatEur(listBudget) else "Presupuesto",
                                fontSize = 11.sp,
                                color = Win95Black,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (!canEdit && isPublicList) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Modo solo lectura (Lista pública)",
                color = Win95Navy,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (listBudget > 0.0 || totalEstimatedCost > 0.0) {
            Spacer(modifier = Modifier.height(8.dp))
            Win95Card {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Ini.: ${formatEur(listBudget)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Win95Black)
                        Text(text = "Est.: ${formatEur(totalEstimatedCost)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Win95Black)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Comp.: ${formatEur(totalBoughtCost)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Win95Black)
                        Text(
                            text = "Rest.: ${formatEur(remainingBudget)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isBudgetExceeded) Color(0xFF800000) else Win95Black
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val percentageUsed = if (listBudget > 0.0) (totalEstimatedCost / listBudget * 100).toInt() else 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Uso del presupuesto:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Win95Black)
                        Text(text = "$percentageUsed%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isBudgetExceeded) Color(0xFF800000) else Win95Black)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val progress = if (listBudget > 0.0) (totalEstimatedCost / listBudget).toFloat().coerceIn(0f, 1f) else 0f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .win95Sunken()
                            .background(Win95White)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .background(if (isBudgetExceeded) Color(0xFF800000) else Win95Navy)
                        )
                    }
                    if (isBudgetExceeded) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "⚠️ ¡Presupuesto excedido!",
                            color = Color(0xFF800000),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Win95Button(
            onClick = {
                editingItemIndex = null
                productNameInput = ""
                quantityInput = "1.0"
                unitInput = "unidades"
                unitPriceInput = "0.0"
                categoryInput = "Otros"
                isCategoryManual = false
                showProductDialog = true
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = canEdit
        ) {
            Text("+ Añadir producto", fontWeight = FontWeight.Bold, color = Win95Black)
        }

        Spacer(modifier = Modifier.height(12.dp))

        errorMessage?.let { message ->
            Text(text = message, color = Color(0xFF800000), fontSize = 13.sp)
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (shoppingItems.isEmpty()) {
            Text("Todavía no hay productos en esta lista.", fontSize = 13.sp, color = Win95Black)
        } else {
            val presentCategories = ShoppingCategories.filter { cat ->
                shoppingItems.any { it.item.category == cat }
            }
            val extraCategories = shoppingItems.map { it.item.category }.distinct().filter { it !in ShoppingCategories }
            val allCategories = presentCategories + extraCategories

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                allCategories.forEach { category ->
                    val categoryItems = shoppingItems.filter { it.item.category == category }
                    if (categoryItems.isNotEmpty()) {
                        val categoryCost = categoryItems.sumOf { it.item.quantity * it.item.unitPrice }

                        item(key = "header_$category") {
                            Win95CategoryHeader(title = "$category (${categoryItems.size}) - ${formatEur(categoryCost)}")
                        }

                        val sortedCategoryItems = categoryItems.sortedWith(
                            compareBy<ShoppingItemEntry> { it.item.bought }
                                .thenByDescending { it.item.important }
                                .thenBy { it.item.name.lowercase() }
                        )

                        items(
                            items = sortedCategoryItems,
                            key = { "${it.index}_${it.item.name}" }
                        ) { entry ->
                            val idx = entry.index
                            val item = entry.item
                            val itemTotalCost = item.quantity * item.unitPrice

                            val cardColor = if (item.important) Color(0xFFFFFAD0) else Win95Gray
                            val cardBorder = if (item.important) Color(0xFFB8860B) else null

                            Win95Card(
                                color = cardColor,
                                borderColor = cardBorder
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = canEdit) {
                                            editingItemIndex = idx
                                            productNameInput = item.name
                                            quantityInput = item.quantity.toString()
                                            unitInput = item.unit
                                            unitPriceInput = item.unitPrice.toString()
                                            categoryInput = item.category
                                            isCategoryManual = true
                                            showProductDialog = true
                                        }
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = item.bought,
                                            onCheckedChange = { checked ->
                                                val targetOwnerId = if (ownerId.isNotBlank()) ownerId else (currentUser?.uid ?: "local_user")
                                                if (idx in rawProductsList.indices && targetOwnerId.isNotBlank()) {
                                                    val updatedList = rawProductsList.mapIndexed { i, map ->
                                                        if (i == idx) {
                                                            map.toMutableMap().apply {
                                                                put("bought", checked)
                                                                put("updatedAt", System.currentTimeMillis())
                                                            }
                                                        } else map
                                                    }

                                                    Firebase.firestore
                                                        .collection("users")
                                                        .document(targetOwnerId)
                                                        .collection("lists")
                                                        .document(listId)
                                                        .update("products", updatedList)
                                                }
                                            },
                                            enabled = canEdit
                                        )

                                        Win95OutlinedButton(
                                            onClick = {
                                                val targetOwnerId = if (ownerId.isNotBlank()) ownerId else (currentUser?.uid ?: "local_user")
                                                if (idx in rawProductsList.indices && targetOwnerId.isNotBlank()) {
                                                    val updatedList = rawProductsList.mapIndexed { i, map ->
                                                        if (i == idx) {
                                                            map.toMutableMap().apply {
                                                                put("important", !item.important)
                                                                put("updatedAt", System.currentTimeMillis())
                                                            }
                                                        } else map
                                                    }

                                                    Firebase.firestore
                                                        .collection("users")
                                                        .document(targetOwnerId)
                                                        .collection("lists")
                                                        .document(listId)
                                                        .update("products", updatedList)
                                                }
                                            },
                                            enabled = canEdit,
                                            modifier = Modifier.background(Color(0xFFFFD700))
                                        ) {
                                            Text(
                                                text = if (item.important) "★" else "☆",
                                                fontSize = 14.sp,
                                                color = Win95Black,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        Text(
                                            text = item.name.toTitleCase(),
                                            fontWeight = if (item.important) FontWeight.Bold else FontWeight.Medium,
                                            textDecoration = if (item.bought) TextDecoration.LineThrough else TextDecoration.None,
                                            color = Win95Black,
                                            fontSize = 15.sp,
                                            modifier = Modifier.weight(1f)
                                        )

                                        Text(
                                            text = formatEur(itemTotalCost),
                                            fontWeight = FontWeight.Bold,
                                            color = Win95Black,
                                            fontSize = 14.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "Cant: ${item.quantity} ${item.unit}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Win95Black
                                            )
                                            if (item.unitPrice > 0.0) {
                                                Text(
                                                    text = "Precio/u: ${formatEur(item.unitPrice)}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Win95Black
                                                )
                                            }
                                        }

                                        Win95OutlinedButton(
                                            onClick = {
                                                val targetOwnerId = if (ownerId.isNotBlank()) ownerId else (currentUser?.uid ?: "local_user")
                                                if (idx in rawProductsList.indices && targetOwnerId.isNotBlank()) {
                                                    val updatedList = rawProductsList.filterIndexed { i, _ -> i != idx }

                                                    Firebase.firestore
                                                        .collection("users")
                                                        .document(targetOwnerId)
                                                        .collection("lists")
                                                        .document(listId)
                                                        .update("products", updatedList)
                                                }
                                            },
                                            enabled = canEdit
                                        ) {
                                            Text("Eliminar", fontSize = 11.sp, color = Color(0xFF800000), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBudgetDialog) {
        Win95Dialog(
            onDismissRequest = { showBudgetDialog = false },
            title = "Presupuesto",
            content = {
                Win95TextField(
                    value = budgetInput,
                    onValueChange = { budgetInput = it },
                    label = "Presupuesto máximo (€)",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                Win95Button(
                    onClick = {
                        val newBudget = parseLocalizedDouble(budgetInput, 0.0)
                        if (!isPreview) {
                            val targetOwnerId = if (ownerId.isNotBlank()) ownerId else (currentUser?.uid ?: "local_user")
                            Firebase.firestore
                                .collection("users")
                                .document(targetOwnerId)
                                .collection("lists")
                                .document(listId)
                                .update(
                                    mapOf(
                                        "budget" to newBudget,
                                        "updatedAt" to System.currentTimeMillis()
                                    )
                                )
                                .addOnSuccessListener {
                                    listBudget = newBudget
                                    showBudgetDialog = false
                                }
                        } else {
                            listBudget = newBudget
                            showBudgetDialog = false
                        }
                    }
                ) {
                    Text("Guardar", color = Win95Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Win95Button(onClick = { showBudgetDialog = false }) {
                    Text("Cancelar", color = Win95Black)
                }
            }
        )
    }

    if (showProductDialog) {
        val matchingSuggestions = remember(productNameInput, productTemplates) {
            val q = productNameInput.trim().lowercase()
            if (q.length >= 2) {
                productTemplates.values.filter { it.name.lowercase().contains(q) }.take(5)
            } else {
                emptyList()
            }
        }

        Win95Dialog(
            onDismissRequest = { showProductDialog = false },
            title = if (editingItemIndex == null) "Añadir producto" else "Editar producto",
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Win95TextField(
                        value = productNameInput,
                        onValueChange = {
                            productNameInput = it
                            if (!isCategoryManual) {
                                categoryInput = detectCategory(it)
                            }
                        },
                        label = "Nombre del producto",
                        singleLine = true
                    )

                    if (matchingSuggestions.isNotEmpty() && editingItemIndex == null) {
                        Win95Card {
                            Column(modifier = Modifier.padding(4.dp)) {
                                Text(text = "Sugerencias:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Win95Black)
                                matchingSuggestions.forEach { template ->
                                    Text(
                                        text = "• ${template.name.toTitleCase()} (${template.unit}, ${formatEur(template.unitPrice)})",
                                        fontSize = 12.sp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                productNameInput = template.name
                                                quantityInput = template.quantity.toString()
                                                unitInput = template.unit
                                                unitPriceInput = template.unitPrice.toString()
                                                categoryInput = template.category
                                                isCategoryManual = true
                                            }
                                            .padding(vertical = 2.dp),
                                        color = Win95Navy
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Win95TextField(
                            value = quantityInput,
                            onValueChange = { quantityInput = it },
                            label = "Cantidad",
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            Win95TextField(
                                value = unitInput,
                                onValueChange = {},
                                label = "Unidad",
                                enabled = false,
                                modifier = Modifier.clickable { unitExpanded = true }
                            )
                            DropdownMenu(
                                expanded = unitExpanded,
                                onDismissRequest = { unitExpanded = false }
                            ) {
                                ShoppingUnits.forEach { unit ->
                                    DropdownMenuItem(
                                        text = { Text(unit) },
                                        onClick = {
                                            unitInput = unit
                                            unitExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Win95TextField(
                        value = unitPriceInput,
                        onValueChange = { unitPriceInput = it },
                        label = "Precio unitario (€)",
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Win95TextField(
                            value = categoryInput,
                            onValueChange = {},
                            label = "Categoría",
                            enabled = false,
                            modifier = Modifier.clickable { categoryExpanded = true }
                        )
                        DropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false }
                        ) {
                            ShoppingCategories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        categoryInput = cat
                                        isCategoryManual = true
                                        categoryExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Win95Button(
                    onClick = {
                        val name = productNameInput.trim()
                        val qty = parseLocalizedDouble(quantityInput, 1.0)
                        val price = parseLocalizedDouble(unitPriceInput, 0.0)

                        if (qty <= 0.0) {
                            errorMessage = "La cantidad debe ser mayor que 0."
                            showProductDialog = false
                            return@Win95Button
                        }

                        if (name.isNotBlank() && !isPreview) {
                            val targetOwnerId = if (ownerId.isNotBlank()) ownerId else (currentUser?.uid ?: "local_user")
                            val timestamp = System.currentTimeMillis()
                            val creatorUid = currentUser?.uid ?: "local_user"

                            val productMap = mapOf(
                                "name" to name,
                                "bought" to (editingItemIndex?.let { idx -> rawProductsList.getOrNull(idx)?.get("bought") as? Boolean } ?: false),
                                "important" to (editingItemIndex?.let { idx -> rawProductsList.getOrNull(idx)?.get("important") as? Boolean } ?: false),
                                "createdBy" to (editingItemIndex?.let { idx -> rawProductsList.getOrNull(idx)?.get("createdBy") as? String } ?: creatorUid),
                                "createdAt" to (editingItemIndex?.let { idx -> (rawProductsList.getOrNull(idx)?.get("createdAt") as? Number)?.toLong() } ?: timestamp),
                                "updatedAt" to timestamp,
                                "quantity" to qty,
                                "unit" to unitInput,
                                "unitPrice" to price,
                                "category" to categoryInput
                            )

                            val updatedList = if (editingItemIndex != null) {
                                rawProductsList.mapIndexed { i, map ->
                                    if (i == editingItemIndex) productMap else map
                                }
                            } else {
                                rawProductsList + productMap
                            }

                            Firebase.firestore
                                .collection("users")
                                .document(targetOwnerId)
                                .collection("lists")
                                .document(listId)
                                .update("products", updatedList)
                                .addOnSuccessListener {
                                    showProductDialog = false
                                }
                        } else if (name.isNotBlank()) {
                            showProductDialog = false
                        }
                    },
                    enabled = productNameInput.isNotBlank()
                ) {
                    Text("Guardar", color = Win95Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Win95Button(onClick = { showProductDialog = false }) {
                    Text("Cancelar", color = Win95Black)
                }
            }
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Renombrar lista") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text("Nuevo nombre") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = renameInput.trim()
                        if (trimmed.isNotBlank() && !isPreview) {
                            val currentUid = currentUser?.uid ?: "local_user"
                            val targetOwnerId = if (ownerId.isNotBlank()) ownerId else currentUid
                            Firebase.firestore
                                .collection("users")
                                .document(targetOwnerId)
                                .collection("lists")
                                .document(listId)
                                .update(
                                    mapOf(
                                        "name" to trimmed,
                                        "updatedAt" to System.currentTimeMillis()
                                    )
                                )
                                .addOnFailureListener { error ->
                                    Log.e(TAG, "Error al renombrar la lista", error)
                                    errorMessage = "No se pudo renombrar la lista."
                                }
                        }
                        showRenameDialog = false
                    },
                    enabled = renameInput.isNotBlank()
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text("Información de la lista") },
            text = {
                Column {
                    if (listCode.isNotBlank()) {
                        Text(text = "Código: $listCode", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Text(
                        text = "Estado actual:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .win97Border(isRaised = true)
                            .clickable(enabled = canEdit) {
                                if (!isPreview) {
                                    val currentUid = currentUser?.uid ?: "local_user"
                                    val targetOwnerId = if (ownerId.isNotBlank()) ownerId else currentUid
                                    Firebase.firestore
                                        .collection("users")
                                        .document(targetOwnerId)
                                        .collection("lists")
                                        .document(listId)
                                        .update("isPublic", !isPublicList)
                                        .addOnFailureListener { error ->
                                            Log.e(TAG, "Error al cambiar visibilidad", error)
                                            errorMessage = "No se pudo cambiar la visibilidad."
                                        }
                                }
                            }
                            .padding(4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = if (isPublicList) "Pública (Solo lectura para no miembros)" else "Privada (Requiere autorización)",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (canEdit) "Toca para cambiar a ${if (isPublicList) "Privada" else "Pública"}" else "Solo lectura",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ListScreenPreview() {
    ShopListTheme {
        ListScreen(
            listId = "preview",
            currentUser = null
        )
    }
}
