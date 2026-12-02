package cl.duoc.secatufruta.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.secatufruta.data.model.CarritoEntity
import cl.duoc.secatufruta.data.model.ProductoEntity
import cl.duoc.secatufruta.data.repository.CarritoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ── UiState ──────────────────────────────────────────────────────────────────

data class CarritoUiState(
    val pedidoConfirmado: Boolean = false,
    val cargando: Boolean = false,
    val ultimoTotalPedido: Int = 0
)

// ── Eventos One-Shot ─────────────────────────────────────────────────────────

sealed interface CarritoEvento {
    data class PedidoExitoso(val total: Int, val mensaje: String) : CarritoEvento
    data class MostrarMensaje(val mensaje: String) : CarritoEvento
}

// ── ViewModel ────────────────────────────────────────────────────────────────

class CarritoViewModel(
    private val repository: CarritoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CarritoUiState())
    val uiState: StateFlow<CarritoUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<CarritoEvento>()
    val eventos: SharedFlow<CarritoEvento> = _eventos.asSharedFlow()

    // ── Consultas ────────────────────────────────────────────────────────────

    fun obtenerCarrito(correo: String): Flow<List<CarritoEntity>> =
        repository.obtenerCarrito(correo)

    fun subtotal(items: List<CarritoEntity>): Int = repository.calcularSubtotal(items)
    fun despacho(items: List<CarritoEntity>): Int = repository.calcularDespacho(items)
    fun total(items: List<CarritoEntity>): Int = repository.calcularTotal(items)

    // ── Acciones ─────────────────────────────────────────────────────────────

    fun agregarAlCarrito(correo: String, producto: ProductoEntity) {
        if (_uiState.value.cargando) return
        viewModelScope.launch {
            repository.agregarProductoAlCarrito(correo, producto)
            _eventos.emit(CarritoEvento.MostrarMensaje("Se agregó un producto"))
        }
    }

    fun eliminarDelCarrito(item: CarritoEntity) {
        if (_uiState.value.cargando) return
        viewModelScope.launch {
            repository.eliminarDelCarrito(item)
        }
    }

    fun eliminarDelCarrito(id: Int) {
        if (_uiState.value.cargando) return
        viewModelScope.launch {
            repository.eliminarDelCarrito(id)
        }
    }

    fun confirmarPedido(
        correo: String,
        items: List<CarritoEntity>,
        catalogoActual: List<ProductoEntity>
    ) {
        if (_uiState.value.cargando || _uiState.value.pedidoConfirmado) return
        _uiState.update { it.copy(cargando = true) }

        viewModelScope.launch {
            try {
                val totalPedido = repository.procesarPedido(correo, items, catalogoActual)
                if (totalPedido != null) {
                    _uiState.update {
                        it.copy(
                            pedidoConfirmado = true,
                            cargando = false,
                            ultimoTotalPedido = totalPedido
                        )
                    }
                    _eventos.emit(
                        CarritoEvento.PedidoExitoso(
                            total = totalPedido,
                            mensaje = "¡Pedido Confirmado! Tu compra por $$totalPedido está Pendiente de Validación."
                        )
                    )
                } else {
                    _uiState.update { it.copy(cargando = false) }
                    _eventos.emit(CarritoEvento.MostrarMensaje("No fue posible confirmar el pedido."))
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                val mensaje = when (e) {
                    is cl.duoc.secatufruta.data.repository.CompraConfirmadaLocalException -> e.message.orEmpty()
                    is java.io.IOException -> "No se pudo conectar con el servidor. Inténtalo nuevamente más tarde."
                    is retrofit2.HttpException -> when (e.code()) {
                        409 -> "El stock o precio cambió, o el pedido ya no está disponible. Revisa el catálogo y el carrito."
                        400 -> "No se pudo confirmar: revisa los datos del carrito."
                        503, 502, 504 -> "El servicio no está disponible. Reintenta con el mismo carrito."
                        else -> "No se pudo confirmar el pedido. Revisa tu historial antes de reintentar."
                    }
                    else -> "No se pudo completar la compra. Revisa tu historial antes de reintentar."
                }
                _eventos.emit(CarritoEvento.MostrarMensaje(mensaje))
            } finally {
                _uiState.update { it.copy(cargando = false) }
            }
        }
    }

    fun resetConfirmacionPedido() =
        _uiState.update { it.copy(pedidoConfirmado = false) }
}
