package cl.duoc.secatufruta.data.remote.dto

data class CrearPedidoRequest(
    val clienteCorreo: String,
    val items: List<ItemPedidoRequest>,
    val total: Int,
    val estado: String = "Pendiente de Validación",
    val claveSolicitud: String? = null
)

data class ItemPedidoRequest(
    val productoId: Int,
    val nombreProducto: String,
    val precioUnitario: Int,
    val cantidad: Int
)

data class PedidoDto(
    val id: Int = 0,
    val clienteCorreo: String,
    val fecha: String,
    val detalle: String,
    val total: Int,
    val estado: String
)

data class ActualizarEstadoPedidoRequest(
    val nuevoEstado: String
)
