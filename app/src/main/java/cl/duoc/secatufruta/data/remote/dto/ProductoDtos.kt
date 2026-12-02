package cl.duoc.secatufruta.data.remote.dto

data class ProductoDto(
    val id: Int = 0,
    val nombre: String,
    val categoria: String,
    val precio: Int,
    val stock: Int,
    val formato: String = "250 gr",
    val codigoQr: String,
    val imagenUri: String = ""
)

data class CrearProductoRequest(
    val nombre: String,
    val categoria: String,
    val precio: Int,
    val stock: Int,
    val formato: String = "250 gr",
    val codigoQr: String,
    val imagenUri: String = ""
)

data class ActualizarStockPrecioRequest(
    val stock: Int,
    val precio: Int,
    val imagenUri: String = ""
)
