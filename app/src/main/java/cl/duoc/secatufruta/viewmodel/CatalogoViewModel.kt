package cl.duoc.secatufruta.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CancellationException
import cl.duoc.secatufruta.data.repository.ActualizacionLocalException
import java.io.IOException
import retrofit2.HttpException
import androidx.lifecycle.viewModelScope
import cl.duoc.secatufruta.data.model.ProductoEntity
import cl.duoc.secatufruta.data.repository.ProductoRepository
import cl.duoc.secatufruta.utils.QrParser
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ── UiState ──────────────────────────────────────────────────────────────────

data class CatalogoUiState(
    val busqueda: String = "",
    val categoriaFiltro: String = "Todos",
    val productoSeleccionado: ProductoEntity? = null,
    val productoEscaneado: ProductoEntity? = null,
    val mostrarModalNuevo: Boolean = false,
    val prodNombre: String = "",
    val prodCategoria: String = "Frutos secos",
    val prodPrecio: String = "",
    val prodStock: String = "",
    val prodImagenUri: String = "",
    val errorProdNombre: String? = null,
    val errorProdPrecio: String? = null,
    val errorProdStock: String? = null,
    val productoAEditar: ProductoEntity? = null,
    val editStockInput: String = "",
    val editPrecioInput: String = "",
    val editImagenUri: String = "",
    val operando: Boolean = false,
    val errorOperacion: String? = null
)

// ── Eventos One-Shot ─────────────────────────────────────────────────────────

sealed interface CatalogoEvento {
    data class MostrarMensaje(val mensaje: String) : CatalogoEvento
    data class ProductoGuardado(val nombre: String) : CatalogoEvento
}

// ── ViewModel ────────────────────────────────────────────────────────────────

class CatalogoViewModel(
    private val repository: ProductoRepository
) : ViewModel() {

    val categorias = listOf("Todos", "Frutos secos", "Semillas", "Deshidratados")

    private val _uiState = MutableStateFlow(CatalogoUiState())
    val uiState: StateFlow<CatalogoUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<CatalogoEvento>()
    val eventos: SharedFlow<CatalogoEvento> = _eventos.asSharedFlow()
    init {
        refrescarCatalogo()
    }

    private fun mensajeError(e: Exception): String = when (e) {
        is ActualizacionLocalException -> e.message.orEmpty()
        is HttpException -> "El servidor rechazó la operación (HTTP ${e.code()})."
        is IOException -> "No se pudo conectar con el servidor. Inténtalo nuevamente más tarde."
        else -> "No se pudo completar la operación. Actualiza el catálogo antes de reintentar."
    }

    private fun ejecutarOperacion(accion: suspend () -> Unit) {
        if (_uiState.value.operando) return
        _uiState.update { it.copy(operando = true, errorOperacion = null) }
        viewModelScope.launch {
            try {
                accion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val mensaje = mensajeError(e)
                _uiState.update { it.copy(errorOperacion = mensaje) }
                _eventos.emit(CatalogoEvento.MostrarMensaje(mensaje))
                if (e is ActualizacionLocalException) {
                    _uiState.update { it.copy(mostrarModalNuevo = false, productoAEditar = null) }
                }
            } finally {
                _uiState.update { it.copy(operando = false) }
            }
        }
    }

    fun refrescarCatalogo() = ejecutarOperacion { repository.sincronizarConBackend() }

    // ── Streams de datos ─────────────────────────────────────────────────────

    val productos: StateFlow<List<ProductoEntity>> = repository.productos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val productosFiltrados: StateFlow<List<ProductoEntity>> = combine(
        productos,
        _uiState
    ) { lista, estado ->
        lista.filter {
            (estado.categoriaFiltro == "Todos" || it.categoria == estado.categoriaFiltro) &&
                it.nombre.contains(estado.busqueda, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ── Búsqueda y filtro ────────────────────────────────────────────────────

    fun onBusquedaChange(texto: String) = _uiState.update { it.copy(busqueda = texto) }
    fun onCategoriaChange(categoria: String) = _uiState.update { it.copy(categoriaFiltro = categoria) }

    // ── Selección de producto ────────────────────────────────────────────────

    fun seleccionarProducto(prod: ProductoEntity?) = _uiState.update { it.copy(productoSeleccionado = prod) }

    // ── Modal nuevo producto ─────────────────────────────────────────────────

    fun abrirModalNuevoProducto() = _uiState.update { it.copy(mostrarModalNuevo = true, prodImagenUri = "", errorOperacion = null) }
    fun cerrarModalNuevoProducto() = _uiState.update { if (it.operando) it else it.copy(mostrarModalNuevo = false) }

    fun onProdNombreChange(valor: String) = _uiState.update { it.copy(prodNombre = valor, errorProdNombre = null) }
    fun onProdCategoriaChange(valor: String) = _uiState.update { it.copy(prodCategoria = valor) }
    fun onProdPrecioChange(valor: String) = _uiState.update { it.copy(prodPrecio = valor, errorProdPrecio = null) }
    fun onProdStockChange(valor: String) = _uiState.update { it.copy(prodStock = valor, errorProdStock = null) }
    fun onProdImagenChange(valor: String) = _uiState.update { it.copy(prodImagenUri = valor) }

    fun validarYGuardarProducto(imagenUri: String) {
        val s = _uiState.value
        val errNombre = if (s.prodNombre.isBlank()) "Ingresa el nombre" else null
        val precioNum = s.prodPrecio.toIntOrNull()
        val errPrecio = if (precioNum == null || precioNum <= 0) "Precio inválido" else null
        val stockNum = s.prodStock.toIntOrNull()
        val errStock = if (stockNum == null || stockNum < 0) "Stock inválido" else null

        _uiState.update { it.copy(errorProdNombre = errNombre, errorProdPrecio = errPrecio, errorProdStock = errStock) }
        if (errNombre != null || errPrecio != null || errStock != null) return

        ejecutarOperacion {
            repository.crearProducto(
                nombre = s.prodNombre,
                categoria = s.prodCategoria,
                precio = precioNum!!,
                stock = stockNum!!,
                imagenUri = imagenUri
            )
            val nombreGuardado = s.prodNombre
            _uiState.update {
                it.copy(
                    prodNombre = "",
                    prodPrecio = "",
                    prodStock = "",
                    prodImagenUri = "",
                    mostrarModalNuevo = false
                )
            }
            _eventos.emit(CatalogoEvento.ProductoGuardado(nombreGuardado))
        }
    }

    // ── Edición inline (admin) ───────────────────────────────────────────────

    fun iniciarEdicionProducto(prod: ProductoEntity) = _uiState.update {
        it.copy(
            productoAEditar = prod,
            editStockInput = prod.stock.toString(),
            editPrecioInput = prod.precio.toString(),
            editImagenUri = prod.imagenUri, errorOperacion = null
        )
    }

    fun cancelarEdicionProducto() = _uiState.update { if (it.operando) it else it.copy(productoAEditar = null) }
    fun onEditStockChange(valor: String) = _uiState.update { it.copy(editStockInput = valor) }
    fun onEditPrecioChange(valor: String) = _uiState.update { it.copy(editPrecioInput = valor) }
    fun onEditImagenChange(valor: String) = _uiState.update { it.copy(editImagenUri = valor) }

    fun confirmarAjusteProducto(prod: ProductoEntity) {
        val s = _uiState.value
        val stock = s.editStockInput.toIntOrNull()
        val precio = s.editPrecioInput.toIntOrNull()
        if (stock == null || stock < 0 || precio == null || precio <= 0) {
            _uiState.update { it.copy(errorOperacion = "Ingresa un stock y un precio válidos.") }
            return
        }
        val imagen = s.editImagenUri
        ejecutarOperacion {
            repository.actualizarStockPrecio(prod.id, stock, precio, imagen)
            _uiState.update { it.copy(productoAEditar = null) }
            _eventos.emit(CatalogoEvento.MostrarMensaje("Stock y precio actualizados: ${prod.nombre}"))
        }
    }

    fun eliminarProducto(id: Int) {
        ejecutarOperacion {
            repository.eliminarProducto(id)
            _eventos.emit(CatalogoEvento.MostrarMensaje("Producto eliminado correctamente"))
        }
    }

    // ── Escáner QR (extraído a QrParser) ─────────────────────────────────────

    fun procesarLecturaQr(textoLeido: String) {
        val encontrado = QrParser.resolverProductoDesdeQr(textoLeido, productos.value)
        _uiState.update {
            it.copy(
                productoEscaneado = encontrado,
                editStockInput = encontrado?.stock?.toString() ?: ""
            )
        }
        viewModelScope.launch {
            if (encontrado != null) {
                _eventos.emit(CatalogoEvento.MostrarMensaje("✓ Producto identificado: ${encontrado.nombre}"))
            } else {
                _eventos.emit(CatalogoEvento.MostrarMensaje("No se encontró producto con ese código QR."))
            }
        }
    }

    fun actualizarStockDesdeEscaner(prod: ProductoEntity) {
        val stock = _uiState.value.editStockInput.toIntOrNull()
        if (stock == null || stock < 0) {
            _uiState.update { it.copy(errorOperacion = "Ingresa un stock válido.") }
            return
        }
        ejecutarOperacion {
            repository.actualizarStockPrecio(prod.id, stock, prod.precio, prod.imagenUri)
            _uiState.update { it.copy(productoEscaneado = prod.copy(stock = stock)) }
            _eventos.emit(CatalogoEvento.MostrarMensaje("Stock actualizado a $stock unidades"))
        }
    }
}
