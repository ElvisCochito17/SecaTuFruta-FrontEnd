package cl.duoc.secatufruta.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.secatufruta.data.model.PuntoSucursal
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ── UiState ──────────────────────────────────────────────────────────────────

data class MapaUiState(
    val busqueda: String = "",
    val categoriaFiltro: String = "Todas", // "Todas", "Tiendas", "Puntos de retiro"
    val sucursales: List<PuntoSucursal> = emptyList(),
    val sucursalesFiltradas: List<PuntoSucursal> = emptyList(),
    val sucursalSeleccionada: PuntoSucursal? = null,
    val mostrarModalDetalles: Boolean = false
)

// ── Eventos One-Shot ─────────────────────────────────────────────────────────

sealed interface MapaEvento {
    data class AbrirRutaNavegacion(val latitud: Double, val longitud: Double, val nombre: String) : MapaEvento
    data class MostrarMensaje(val mensaje: String) : MapaEvento
}

// ── ViewModel ────────────────────────────────────────────────────────────────

class MapaViewModel : ViewModel() {

    private val listaBaseSucursales = listOf(
        PuntoSucursal(
            id = 1,
            nombre = "OYL Casa Matriz • Centro",
            tipo = "Tienda",
            direccion = "Alonso de Ovalle 1586, Santiago",
            horario = "Lun–Sáb 09:00–20:00",
            latitud = -33.4489,
            longitud = -70.6542,
            indicaciones = "A pasos de Metro Moneda. Estacionamiento para clientes por calle San Diego."
        ),
        PuntoSucursal(
            id = 2,
            nombre = "OYL Punto Retiro • Providencia",
            tipo = "Punto de retiro",
            direccion = "Av. Providencia 1244, Providencia",
            horario = "Lun–Dom 10:00–20:30",
            latitud = -33.4254,
            longitud = -70.6164,
            indicaciones = "Galería Suiza Local 12. Retiro express con código QR de compra."
        ),
        PuntoSucursal(
            id = 3,
            nombre = "OYL Sucursal • Ñuñoa",
            tipo = "Tienda",
            direccion = "Irarrázaval 2820, Ñuñoa",
            horario = "Lun–Sáb 09:30–19:30",
            latitud = -33.4534,
            longitud = -70.6011,
            indicaciones = "Frente a Plaza Ñuñoa. Gran variedad a granel y empaques ecológicos."
        ),
        PuntoSucursal(
            id = 4,
            nombre = "OYL Retiro Express • Estación Central",
            tipo = "Punto de retiro",
            direccion = "Av. Libertador Bernardo O'Higgins 3366, Estación Central",
            horario = "Lun–Vie 09:00–19:00",
            latitud = -33.4522,
            longitud = -70.6815,
            indicaciones = "Sector terminal San Borja. Lockers inteligentes para retiro 24/7."
        )
    )

    private val _uiState = MutableStateFlow(
        MapaUiState(
            sucursales = listaBaseSucursales,
            sucursalesFiltradas = listaBaseSucursales,
            sucursalSeleccionada = listaBaseSucursales.firstOrNull()
        )
    )
    val uiState: StateFlow<MapaUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<MapaEvento>()
    val eventos: SharedFlow<MapaEvento> = _eventos.asSharedFlow()

    fun onBusquedaChange(texto: String) {
        _uiState.update { estado ->
            val filtrada = filtrarLista(estado.sucursales, texto, estado.categoriaFiltro)
            estado.copy(busqueda = texto, sucursalesFiltradas = filtrada)
        }
    }

    fun onCategoriaChange(categoria: String) {
        _uiState.update { estado ->
            val filtrada = filtrarLista(estado.sucursales, estado.busqueda, categoria)
            estado.copy(categoriaFiltro = categoria, sucursalesFiltradas = filtrada)
        }
    }

    fun seleccionarSucursal(sucursal: PuntoSucursal?) {
        _uiState.update { it.copy(sucursalSeleccionada = sucursal) }
    }

    fun abrirDetallesSucursal(sucursal: PuntoSucursal) {
        _uiState.update {
            it.copy(
                sucursalSeleccionada = sucursal,
                mostrarModalDetalles = true
            )
        }
    }

    fun cerrarDetallesModal() {
        _uiState.update { it.copy(mostrarModalDetalles = false) }
    }

    fun solicitarComoLlegar(sucursal: PuntoSucursal) {
        viewModelScope.launch {
            _eventos.emit(
                MapaEvento.AbrirRutaNavegacion(
                    latitud = sucursal.latitud,
                    longitud = sucursal.longitud,
                    nombre = sucursal.nombre
                )
            )
        }
    }

    private fun filtrarLista(
        lista: List<PuntoSucursal>,
        texto: String,
        categoria: String
    ): List<PuntoSucursal> {
        return lista.filter { suc ->
            val coincideCategoria = when (categoria) {
                "Tiendas" -> suc.tipo.equals("Tienda", ignoreCase = true)
                "Puntos de retiro" -> suc.tipo.equals("Punto de retiro", ignoreCase = true)
                else -> true
            }
            val coincideTexto = texto.isBlank() ||
                suc.nombre.contains(texto, ignoreCase = true) ||
                suc.direccion.contains(texto, ignoreCase = true)
            coincideCategoria && coincideTexto
        }
    }
}
