package cl.duoc.secatufruta.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.secatufruta.data.model.PedidoEntity
import cl.duoc.secatufruta.data.repository.PedidoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// ── Eventos One-Shot ─────────────────────────────────────────────────────────

sealed interface PedidoEvento {
    data class EstadoActualizado(val pedidoId: Int, val nuevoEstado: String) : PedidoEvento
    data class MostrarMensaje(val mensaje: String) : PedidoEvento
}

// ── ViewModel ────────────────────────────────────────────────────────────────

class PedidosViewModel(
    private val repository: PedidoRepository
) : ViewModel() {

    private var procesandoOperacion: Boolean = false

    val todosLosPedidos: StateFlow<List<PedidoEntity>> = repository.todosLosPedidos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _eventos = MutableSharedFlow<PedidoEvento>()
    val eventos: SharedFlow<PedidoEvento> = _eventos.asSharedFlow()

    init {
        cargarPedidosAdmin()
    }

    private fun mensajeError(error: Throwable?): String = when (error) {
        is java.io.IOException -> "No se pudo conectar con el servidor. Inténtalo nuevamente más tarde."
        is retrofit2.HttpException -> when (error.code()) {
            409 -> "No se puede realizar este cambio. Actualiza los pedidos e inténtalo nuevamente."
            404 -> "El pedido ya no está disponible."
            502, 503, 504 -> "El servicio no está disponible. Inténtalo nuevamente más tarde."
            else -> "El servidor no pudo completar la operación (HTTP ${error.code()})."
        }
        else -> "No se pudo completar la operación. Actualiza los pedidos antes de reintentar."
    }

    fun cargarPedidosAdmin() {
        viewModelScope.launch {
            val resultado = repository.obtenerTodosLosPedidosRemotos()
            if (resultado.isFailure) {
                _eventos.emit(PedidoEvento.MostrarMensaje(mensajeError(resultado.exceptionOrNull())))
            }
        }
    }

    fun pedidosFiltrados(correo: String?, esAdmin: Boolean): Flow<List<PedidoEntity>> {
        return todosLosPedidos.map { lista ->
            if (esAdmin) lista else lista.filter { it.clienteCorreo == correo }
        }
    }

    fun avanzarEstadoPedido(pedido: PedidoEntity) {
        if (procesandoOperacion) return
        procesandoOperacion = true

        val siguiente = when (pedido.estado) {
            "Pendiente de Validación" -> "Confirmado"
            "Confirmado"             -> "Preparado"
            "Preparado"              -> "Entregado"
            else                     -> "Entregado"
        }

        viewModelScope.launch {
            try {
                val resultado = repository.actualizarEstadoPedidoRemoto(pedido.id.toLong(), siguiente)
                if (resultado.isSuccess) {
                    repository.obtenerTodosLosPedidosRemotos()
                    _eventos.emit(PedidoEvento.MostrarMensaje("Pedido #00${pedido.id} actualizado a '$siguiente'"))
                    _eventos.emit(PedidoEvento.EstadoActualizado(pedidoId = pedido.id, nuevoEstado = siguiente))
                } else {
                    _eventos.emit(PedidoEvento.MostrarMensaje(mensajeError(resultado.exceptionOrNull())))
                }
            } finally {
                procesandoOperacion = false
            }
        }
    }

    fun cancelarPedido(pedido: PedidoEntity) {
        if (procesandoOperacion) return
        procesandoOperacion = true

        viewModelScope.launch {
            try {
                val resultado = repository.actualizarEstadoPedidoRemoto(pedido.id.toLong(), "Cancelado")
                if (resultado.isSuccess) {
                    repository.obtenerTodosLosPedidosRemotos()
                    _eventos.emit(PedidoEvento.MostrarMensaje("Pedido #00${pedido.id} cancelado correctamente"))
                    _eventos.emit(PedidoEvento.EstadoActualizado(pedidoId = pedido.id, nuevoEstado = "Cancelado"))
                } else {
                    _eventos.emit(PedidoEvento.MostrarMensaje(mensajeError(resultado.exceptionOrNull())))
                }
            } finally {
                procesandoOperacion = false
            }
        }
    }
}
