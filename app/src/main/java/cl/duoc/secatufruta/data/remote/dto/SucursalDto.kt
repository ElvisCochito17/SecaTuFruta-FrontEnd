package cl.duoc.secatufruta.data.remote.dto

data class SucursalDto(
    val id: Int,
    val nombre: String,
    val tipo: String,
    val direccion: String,
    val horario: String,
    val latitud: Double,
    val longitud: Double,
    val indicaciones: String = ""
)
