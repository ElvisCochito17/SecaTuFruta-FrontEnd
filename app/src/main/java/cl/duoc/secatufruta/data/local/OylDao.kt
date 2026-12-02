package cl.duoc.secatufruta.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import cl.duoc.secatufruta.data.model.CarritoEntity
import cl.duoc.secatufruta.data.model.PedidoEntity
import cl.duoc.secatufruta.data.model.ProductoEntity
import cl.duoc.secatufruta.data.model.UsuarioEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OylDao {
    @Query("SELECT * FROM usuarios WHERE correo = :correo AND password = :pass LIMIT 1")
    suspend fun login(correo: String, pass: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun obtenerUsuarioPorCorreo(correo: String): UsuarioEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun registrarUsuario(usuario: UsuarioEntity)

    @Query("SELECT * FROM productos")
    fun obtenerProductos(): Flow<List<ProductoEntity>>

    @Query("SELECT * FROM productos WHERE codigoQr = :qr LIMIT 1")
    suspend fun buscarPorQr(qr: String): ProductoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarProducto(producto: ProductoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarProductos(productos: List<ProductoEntity>)

    @Query("DELETE FROM productos")
    suspend fun eliminarTodosLosProductos()

    @Transaction
    suspend fun reemplazarCatalogo(productos: List<ProductoEntity>) {
        eliminarTodosLosProductos()
        guardarProductos(productos)
    }

    @Query("UPDATE productos SET stock = :nuevoStock, precio = :nuevoPrecio WHERE id = :id")
    suspend fun actualizarStockPrecio(id: Int, nuevoStock: Int, nuevoPrecio: Int)

    @Query("UPDATE productos SET stock = :nuevoStock, precio = :nuevoPrecio, imagenUri = :nuevaImagen WHERE id = :id")
    suspend fun actualizarStockPrecioImagen(id: Int, nuevoStock: Int, nuevoPrecio: Int, nuevaImagen: String)

    @Query("DELETE FROM productos WHERE id = :id")
    suspend fun eliminarProducto(id: Int)

    @Query("SELECT * FROM carrito WHERE clienteCorreo = :correo")
    fun obtenerCarrito(correo: String): Flow<List<CarritoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun agregarAlCarrito(item: CarritoEntity)

    @Query("DELETE FROM carrito WHERE id = :id")
    suspend fun eliminarItemCarrito(id: Int)

    @Query("DELETE FROM carrito WHERE clienteCorreo = :correo")
    suspend fun vaciarCarrito(correo: String)

    @Query("SELECT * FROM pedidos ORDER BY id DESC")
    fun obtenerTodosLosPedidos(): Flow<List<PedidoEntity>>

    @Query("SELECT * FROM pedidos WHERE clienteCorreo = :correo ORDER BY id DESC")
    fun obtenerPedidosCliente(correo: String): Flow<List<PedidoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun crearPedido(pedido: PedidoEntity)

    @Query("DELETE FROM pedidos")
    suspend fun eliminarTodosLosPedidos()

    @Transaction
    suspend fun guardarCompraConfirmada(pedido: PedidoEntity, items: List<CarritoEntity>) {
        crearPedido(pedido)
        items.forEach { eliminarItemCarrito(it.id) }
    }

    @Transaction
    suspend fun reemplazarPedidos(pedidos: List<PedidoEntity>) {
        eliminarTodosLosPedidos()
        pedidos.forEach { crearPedido(it) }
    }

    @Query("UPDATE pedidos SET estado = :nuevoEstado WHERE id = :pedidoId")
    suspend fun cambiarEstadoPedido(pedidoId: Int, nuevoEstado: String)
}
