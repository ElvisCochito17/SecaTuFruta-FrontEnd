package cl.duoc.secatufruta.data.remote.dto

data class LoginRequest(
    val correo: String,
    val password: String
)

data class RegistroRequest(
    val correo: String,
    val nombre: String,
    val password: String,
    val telefono: String,
    val direccion: String,
    val rol: String = "CLIENTE"
)

data class ActualizarUsuarioRequest(
    val nombre: String,
    val telefono: String,
    val direccion: String
)

data class UsuarioDto(
    val correo: String,
    val nombre: String,
    val telefono: String,
    val direccion: String,
    val rol: String
)
