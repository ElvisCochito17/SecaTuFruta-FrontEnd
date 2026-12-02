package cl.duoc.secatufruta.data.repository

import cl.duoc.secatufruta.data.local.OylDao
import cl.duoc.secatufruta.data.model.CarritoEntity
import cl.duoc.secatufruta.data.model.ProductoEntity
import cl.duoc.secatufruta.data.remote.ApiService
import cl.duoc.secatufruta.data.remote.dto.CrearPedidoRequest
import cl.duoc.secatufruta.data.remote.dto.ItemPedidoRequest
import cl.duoc.secatufruta.data.remote.mapper.toEntity
import kotlinx.coroutines.flow.Flow

class CarritoRepository(
    private val dao: OylDao,
    private val api: ApiService,
    private val claveInstalacion: String = java.util.UUID.randomUUID().toString()
) {

    fun obtenerCarrito(correo: String): Flow<List<CarritoEntity>> =
        dao.obtenerCarrito(correo)

    suspend fun agregarProductoAlCarrito(correo: String, producto: ProductoEntity) {
        if (producto.stock <= 0) return
        dao.agregarAlCarrito(
            CarritoEntity(
                clienteCorreo = correo,
                productoId = producto.id,
                nombreProducto = producto.nombre,
                precioUnitario = producto.precio,
                cantidad = 1
            )
        )
    }

    suspend fun eliminarDelCarrito(item: CarritoEntity) {
        dao.eliminarItemCarrito(item.id)
    }

    suspend fun eliminarDelCarrito(id: Int) {
        dao.eliminarItemCarrito(id)
    }

    fun calcularSubtotal(items: List<CarritoEntity>): Int =
        items.sumOf { it.precioUnitario * it.cantidad }

    fun calcularDespacho(items: List<CarritoEntity>): Int =
        if (items.isEmpty()) 0 else 2_000

    fun calcularTotal(items: List<CarritoEntity>): Int =
        calcularSubtotal(items) + calcularDespacho(items)

    /** El servidor reserva el stock; Room solo refleja compras confirmadas. */
    @Suppress("UNUSED_PARAMETER")
    suspend fun procesarPedido(
        correo: String,
        items: List<CarritoEntity>,
        catalogoActual: List<ProductoEntity>
    ): Int? {
        if (items.isEmpty()) return null
        require(items.all { it.clienteCorreo == correo && it.cantidad > 0 })
        val total = calcularTotal(items)
        // Misma instalación y mismas filas del carrito => misma clave en reintentos.
        val firma = claveInstalacion + "|" + correo + "|" + items.sortedBy { it.id }
            .joinToString(";") { "${it.id}:${it.productoId}:${it.cantidad}:${it.precioUnitario}" }
        val clave = java.util.UUID.nameUUIDFromBytes(firma.toByteArray(Charsets.UTF_8)).toString()
        val pedidoDto = api.crearPedido(CrearPedidoRequest(
            clienteCorreo = correo,
            items = items.map { ItemPedidoRequest(it.productoId, it.nombreProducto, it.precioUnitario, it.cantidad) },
            total = total,
            claveSolicitud = clave
        ))
        check(pedidoDto.id > 0) { "El servidor no devolvió un pedido válido" }
        try {
            dao.guardarCompraConfirmada(pedidoDto.toEntity(), items)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            throw CompraConfirmadaLocalException(e)
        }
        // La compra ya existe: un fallo de refresco no debe convertirla en una compra fallida.
        try {
            val catalogo = api.getProductos().map { it.toEntity() }
            check(catalogo.all { it.id > 0 })
            dao.reemplazarCatalogo(catalogo)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) { /* Se refresca al volver al catálogo. */ }
        return pedidoDto.total
    }
}

class CompraConfirmadaLocalException(causa: Exception) : Exception(
    "El servidor registró el pedido, pero no se pudo actualizar el carrito. Reintenta con el mismo carrito para recuperar la confirmación.", causa
)
