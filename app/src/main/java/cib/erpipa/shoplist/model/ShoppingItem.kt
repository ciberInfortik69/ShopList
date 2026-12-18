package cib.erpipa.shoplist.model

/**
 * Representa un producto dentro de una lista de la compra.
 *
 * @param name Nombre del producto.
 * @param bought Indica si el producto ya ha sido comprado.
 * @param important Indica si el producto está destacado como importante.
 * @param createdBy UID del usuario que añadió el producto.
 * @param createdAt Fecha de creación del producto.
 * @param updatedAt Fecha de la última modificación.
 * @param quantity Cantidad del producto.
 * @param unit Unidad de medida.
 * @param unitPrice Precio unitario.
 * @param category Categoría del producto.
 */
data class ShoppingItem(
    val name: String = "",
    val bought: Boolean = false,
    val important: Boolean = false,
    val createdBy: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val quantity: Double = 1.0,
    val unit: String = "unidades",
    val unitPrice: Double = 0.0,
    val category: String = "Otros"
)
