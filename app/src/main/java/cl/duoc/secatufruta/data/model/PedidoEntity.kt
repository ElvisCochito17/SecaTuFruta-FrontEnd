package cl.duoc.secatufruta.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pedidos")
data class PedidoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val clienteCorreo: String,
    val fecha: String,
    val detalle: String,
    val total: Int,
    val estado: String
)