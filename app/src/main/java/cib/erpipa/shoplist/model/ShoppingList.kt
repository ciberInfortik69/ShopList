package cib.erpipa.shoplist.model

/**
 * Representa una lista de la compra compartida.
 *
 * @param name Nombre de la lista.
 * @param code Código de la lista.
 * @param isPublic Indica si la lista es pública.
 * @param ownerId UID del usuario que creó la lista.
 * @param createdAt Fecha de creación de la lista.
 * @param updatedAt Fecha de la última modificación.
 * @param budget Presupuesto asignado a la lista.
 */
data class ShoppingList(
    val name: String = "",
    val code: String = "",
    val isPublic: Boolean = false,
    val isFavorite: Boolean = false,
    val ownerId: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val budget: Double = 0.0
)
 * Modelo de datos que representa una lista de compras individual.
 *
 * @param id Identificador único numérico de la lista.
 * @param name Nombre o título dado a la lista.
 * @param products Lista de nombres de productos que contiene la lista.
 */
data class ShoppingList(
    val id: Int = 0,
    val name: String = "",
    val products: List<String> = emptyList()
)
