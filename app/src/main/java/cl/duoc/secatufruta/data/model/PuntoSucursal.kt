package cl.duoc.secatufruta.data.model

data class PuntoSucursal(
    val id: Int,
    val nombre: String,
    val tipo: String, // "Tienda" o "Punto de retiro"
    val direccion: String,
    val horario: String,
    val latitud: Double,
    val longitud: Double,
    val indicaciones: String = "Presenta tu RUT o comprobante de compra para retirar tus productos."
)
