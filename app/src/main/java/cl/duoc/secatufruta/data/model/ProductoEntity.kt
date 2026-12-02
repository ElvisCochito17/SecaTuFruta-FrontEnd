package cl.duoc.secatufruta.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "productos")
data class ProductoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val categoria: String,
    val precio: Int,
    val stock: Int,
    val formato: String = "250 gr",
    val codigoQr: String,
    val imagenUri: String = ""
)