package cl.duoc.secatufruta.data.repository

import cl.duoc.secatufruta.data.local.OylDao
import cl.duoc.secatufruta.data.model.ProductoEntity
import cl.duoc.secatufruta.data.remote.ApiService
import cl.duoc.secatufruta.data.remote.dto.ActualizarStockPrecioRequest
import cl.duoc.secatufruta.data.remote.dto.CrearProductoRequest
import cl.duoc.secatufruta.data.remote.mapper.toEntity
import cl.duoc.secatufruta.utils.QrParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.withLock

class ProductoRepository(
    private val dao: OylDao,
    private val api: ApiService
) {

    val productos: Flow<List<ProductoEntity>> = dao.obtenerProductos()

    private val mutex = kotlinx.coroutines.sync.Mutex()

    suspend fun actualizarStockPrecio(id: Int, stock: Int, precio: Int, imagenUri: String = "") = mutex.withLock {
        val dto = api.actualizarStockPrecio(id, ActualizarStockPrecioRequest(stock, precio, imagenUri))
        guardarConfirmado { dao.guardarProducto(dto.toEntity()) }
    }

    suspend fun eliminarProducto(id: Int) = mutex.withLock {
        val respuesta = api.eliminarProducto(id)
        if (!respuesta.isSuccessful) throw retrofit2.HttpException(respuesta)
        guardarConfirmado { dao.eliminarProducto(id) }
    }

    suspend fun crearProducto(nombre: String, categoria: String, precio: Int, stock: Int, imagenUri: String) = mutex.withLock {
        val dto = api.crearProducto(CrearProductoRequest(
            nombre = nombre.trim(), categoria = categoria, precio = precio, stock = stock,
            codigoQr = "QR-${java.util.UUID.randomUUID()}", imagenUri = imagenUri
        ))
        guardarConfirmado {
            check(dto.id > 0) { "El servidor no devolvió un ID válido" }
            dao.guardarProducto(dto.toEntity())
        }
    }

    // Si el servidor confirmó la escritura, no volver a enviarla por un error local.
    private suspend fun guardarConfirmado(accion: suspend () -> Unit) {
        try {
            accion()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            throw ActualizacionLocalException(e)
        }
    }

    suspend fun sincronizarConBackend() = mutex.withLock {
        val lista = api.getProductos().map { it.toEntity() }
        check(lista.all { it.id > 0 }) { "Catálogo remoto con IDs inválidos" }
        dao.reemplazarCatalogo(lista)
    }

    fun resolverProductoDesdeQr(textoLeido: String, lista: List<ProductoEntity>): ProductoEntity? =
        QrParser.resolverProductoDesdeQr(textoLeido, lista)
}

class ActualizacionLocalException(causa: Exception) : Exception(
    "El servidor confirmó la operación, pero falló la actualización local. Actualiza el catálogo antes de repetirla.", causa
)
