package cl.duoc.secatufruta.data.repository

import cl.duoc.secatufruta.data.local.OylDao
import cl.duoc.secatufruta.data.model.PedidoEntity
import cl.duoc.secatufruta.data.remote.ApiService
import cl.duoc.secatufruta.data.remote.dto.ActualizarEstadoPedidoRequest
import cl.duoc.secatufruta.data.remote.mapper.toEntity
import kotlinx.coroutines.flow.Flow

class PedidoRepository(
    private val dao: OylDao,
    private val api: ApiService
) {

    val todosLosPedidos: Flow<List<PedidoEntity>> = dao.obtenerTodosLosPedidos()

    fun pedidosPorCliente(correo: String): Flow<List<PedidoEntity>> =
        dao.obtenerPedidosCliente(correo)

    /**
     * Sincroniza y obtiene todos los pedidos del servidor para el rol administrador.
     * Limpia la tabla local antes de guardar la respuesta para ser espejo exacto de MySQL.
     */
    suspend fun obtenerTodosLosPedidosRemotos(): Result<List<PedidoEntity>> {
        return try {
            val response = api.obtenerTodosLosPedidos()
            if (response.isSuccessful && response.body() != null) {
                val dtos = response.body()!!
                val entidades = dtos.map { it.toEntity() }
                dao.reemplazarPedidos(entidades)
                Result.success(entidades)
            } else {
                Result.failure(if (response.isSuccessful) IllegalStateException("Respuesta vacía") else retrofit2.HttpException(response))
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Actualiza el estado de un pedido en el servidor mediante PATCH y lo guarda en Room (REPLACE).
     */
    suspend fun actualizarEstadoPedidoRemoto(pedidoId: Long, nuevoEstado: String): Result<PedidoEntity> {
        return try {
            val response = api.actualizarEstadoPedido(pedidoId, ActualizarEstadoPedidoRequest(nuevoEstado = nuevoEstado))
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!
                val entidad = dto.toEntity()
                dao.crearPedido(entidad)
                Result.success(entidad)
            } else {
                Result.failure(if (response.isSuccessful) IllegalStateException("Respuesta vacía") else retrofit2.HttpException(response))
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Avanza el estado del pedido cumpliendo estrictamente los 4 estados del caso de estudio:
     * "Pendiente de Validación" -> "Confirmado" -> "Preparado" -> "Entregado"
     */
    suspend fun avanzarEstado(pedido: PedidoEntity): String {
        val siguiente = when (pedido.estado) {
            "Pendiente de Validación" -> "Confirmado"
            "Confirmado"             -> "Preparado"
            "Preparado"              -> "Entregado"
            else                     -> "Entregado"
        }

        if (pedido.estado == "Entregado" || pedido.estado == "Cancelado") return pedido.estado
        return actualizarEstadoPedidoRemoto(pedido.id.toLong(), siguiente).getOrThrow().estado
    }

    /**
     * Sincronización de pedidos desde el backend REST.
     * Limpia la tabla local antes de guardar los pedidos obtenidos de la API.
     */
    suspend fun sincronizarPedidos() {
        try {
            val pedidosRemotos = api.getPedidos()
            dao.reemplazarPedidos(pedidosRemotos.map { it.toEntity() })
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Mantiene flujo local de Room
        }
    }
}
