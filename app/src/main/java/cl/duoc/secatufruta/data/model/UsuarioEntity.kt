package cl.duoc.secatufruta.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey val correo: String,
    val nombre: String,
    val password: String,
    val telefono: String,
    val direccion: String,
    val rol: String
)