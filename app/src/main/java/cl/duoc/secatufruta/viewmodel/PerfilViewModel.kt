package cl.duoc.secatufruta.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.secatufruta.data.model.UsuarioEntity
import cl.duoc.secatufruta.data.repository.AuthRepository
import cl.duoc.secatufruta.utils.ResultadoApi
import cl.duoc.secatufruta.utils.ValidationUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ── UiState ──────────────────────────────────────────────────────────────────

data class PerfilUiState(
    // Edición de datos personales
    val modoEdicion: Boolean = false,
    val editNombreInput: String = "",
    val editTelefonoInput: String = "",
    val editDireccionInput: String = "",
    // Selección de Avatar
    val avatarSeleccionado: String = "👩🏻",
    val mostrarModalAvatar: Boolean = false,
    // Modales según rol
    val mostrarModalDirecciones: Boolean = false,
    val direccionDespacho: String = "Santiago, RM",
    val direccionRetiro: String = "Alonso de Ovalle 1586, Santiago (Casa Matriz)",
    val mostrarModalMetodosPago: Boolean = false,
    val metodoPagoSeleccionado: String = "Webpay Plus / Débito",
    val mostrarModalPreferenciasAdmin: Boolean = false,
    val alertaStockMinimo: Int = 10,
    val notificarNuevosPedidos: Boolean = true,
    // Configuración Notificaciones
    val mostrarModalNotificaciones: Boolean = false,
    val notifPedidosActivas: Boolean = true,
    val notifPromocionesActivas: Boolean = false,
    // Auditoría de Permisos de Dispositivo
    val mostrarModalPermisos: Boolean = false,
    val permisoCamaraConcedido: Boolean = false,
    val permisoUbicacionConcedido: Boolean = false,
    // Modal Ayuda y Soporte
    val mostrarModalAyuda: Boolean = false,
    // Modal Confirmar Cerrar Sesión
    val mostrarModalConfirmarCerrarSesion: Boolean = false,
    val errorNombre: String? = null,
    val errorTelefono: String? = null,
    val errorDireccion: String? = null
)

// ── Eventos One-Shot ─────────────────────────────────────────────────────────

sealed interface PerfilEvento {
    data class PerfilActualizado(val usuario: UsuarioEntity) : PerfilEvento
    data class MostrarMensaje(val mensaje: String) : PerfilEvento
    data object CerrarSesionSolicitado : PerfilEvento
}

// ── ViewModel ────────────────────────────────────────────────────────────────

class PerfilViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PerfilUiState())
    val uiState: StateFlow<PerfilUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<PerfilEvento>()
    val eventos: SharedFlow<PerfilEvento> = _eventos.asSharedFlow()

    val avataresDisponibles = listOf("👩🏻", "👨🏻‍💼", "🧑🏽", "👩🏼‍🦱", "🌱", "🌰")
    val metodosPagoDisponibles = listOf(
        "Webpay Plus / Débito",
        "Tarjeta de Crédito (3 cuotas sin interés)",
        "Transferencia Electrónica Directa",
        "Efectivo contra entrega / Retiro"
    )

    // ── Edición de perfil ────────────────────────────────────────────────────

    fun iniciarEdicion(usuario: UsuarioEntity) = _uiState.update {
        it.copy(
            modoEdicion = true,
            editNombreInput = usuario.nombre,
            editTelefonoInput = usuario.telefono,
            editDireccionInput = usuario.direccion,
            errorNombre = ValidationUtils.validarNombre(usuario.nombre),
            errorTelefono = ValidationUtils.validarTelefono(usuario.telefono),
            errorDireccion = ValidationUtils.validarDireccion(usuario.direccion)
        )
    }

    fun cancelarEdicion() = _uiState.update { it.copy(modoEdicion = false) }

    fun onEditNombreChange(valor: String) {
        val limpio = ValidationUtils.filtrarNombre(valor)
        _uiState.update {
            it.copy(
                editNombreInput = limpio,
                errorNombre = ValidationUtils.validarNombre(limpio)
            )
        }
    }

    fun onEditTelefonoChange(valor: String) {
        val limpio = ValidationUtils.filtrarTelefono(valor)
        _uiState.update {
            it.copy(
                editTelefonoInput = limpio,
                errorTelefono = ValidationUtils.validarTelefono(limpio)
            )
        }
    }

    fun onEditDireccionChange(valor: String) {
        val limpio = valor.take(100)
        _uiState.update {
            it.copy(
                editDireccionInput = limpio,
                errorDireccion = ValidationUtils.validarDireccion(limpio)
            )
        }
    }

    fun guardarCambios(usuarioActual: UsuarioEntity, onGuardado: (UsuarioEntity) -> Unit) {
        val s = _uiState.value
        val errNombre = ValidationUtils.validarNombre(s.editNombreInput)
        val errTel = ValidationUtils.validarTelefono(s.editTelefonoInput)
        val errDir = ValidationUtils.validarDireccion(s.editDireccionInput)

        _uiState.update {
            it.copy(
                errorNombre = errNombre,
                errorTelefono = errTel,
                errorDireccion = errDir
            )
        }
        if (errNombre != null || errTel != null || errDir != null) return

        viewModelScope.launch {
            when (val resultado = repository.actualizarPerfil(
                usuarioActual = usuarioActual,
                nombre = s.editNombreInput,
                telefono = ValidationUtils.formatearTelefonoChile(s.editTelefonoInput),
                direccion = s.editDireccionInput
            )) {
                is ResultadoApi.Exito<UsuarioEntity> -> {
                    val actualizado = resultado.datos
                    _uiState.update {
                        it.copy(
                            modoEdicion = false,
                            direccionDespacho = s.editDireccionInput.ifBlank { it.direccionDespacho }
                        )
                    }
                    _eventos.emit(PerfilEvento.PerfilActualizado(actualizado))
                    _eventos.emit(PerfilEvento.MostrarMensaje("Perfil guardado con éxito."))
                    onGuardado(actualizado)
                }
                is ResultadoApi.Error -> {
                    _eventos.emit(PerfilEvento.MostrarMensaje(resultado.mensaje))
                }
                is ResultadoApi.Cargando -> {}
            }
        }
    }

    // ── Avatar ───────────────────────────────────────────────────────────────

    fun abrirModalAvatar() = _uiState.update { it.copy(mostrarModalAvatar = true) }
    fun cerrarModalAvatar() = _uiState.update { it.copy(mostrarModalAvatar = false) }
    fun seleccionarAvatar(avatar: String) = _uiState.update {
        it.copy(avatarSeleccionado = avatar, mostrarModalAvatar = false)
    }

    // ── Opciones de Cliente: Direcciones y Métodos de Pago ───────────────────

    fun abrirModalDirecciones() = _uiState.update { it.copy(mostrarModalDirecciones = true) }
    fun cerrarModalDirecciones() = _uiState.update { it.copy(mostrarModalDirecciones = false) }
    fun actualizarDireccionDespacho(nueva: String) = _uiState.update { it.copy(direccionDespacho = nueva) }

    fun abrirModalMetodosPago() = _uiState.update { it.copy(mostrarModalMetodosPago = true) }
    fun cerrarModalMetodosPago() = _uiState.update { it.copy(mostrarModalMetodosPago = false) }
    fun seleccionarMetodoPago(metodo: String) = _uiState.update {
        it.copy(metodoPagoSeleccionado = metodo, mostrarModalMetodosPago = false)
    }

    // ── Opciones de Admin: Preferencias Operativas ───────────────────────────

    fun abrirModalPreferenciasAdmin() = _uiState.update { it.copy(mostrarModalPreferenciasAdmin = true) }
    fun cerrarModalPreferenciasAdmin() = _uiState.update { it.copy(mostrarModalPreferenciasAdmin = false) }
    fun onAlertaStockChange(stock: Int) = _uiState.update { it.copy(alertaStockMinimo = stock) }
    fun toggleNotificarNuevosPedidos(activo: Boolean) = _uiState.update { it.copy(notificarNuevosPedidos = activo) }

    // ── Notificaciones ───────────────────────────────────────────────────────

    fun abrirModalNotificaciones() = _uiState.update { it.copy(mostrarModalNotificaciones = true) }
    fun cerrarModalNotificaciones() = _uiState.update { it.copy(mostrarModalNotificaciones = false) }
    fun toggleNotifPedidos(activa: Boolean) = _uiState.update { it.copy(notifPedidosActivas = activa) }
    fun toggleNotifPromociones(activa: Boolean) = _uiState.update { it.copy(notifPromocionesActivas = activa) }

    // ── Permisos ─────────────────────────────────────────────────────────────

    fun abrirModalPermisos() = _uiState.update { it.copy(mostrarModalPermisos = true) }
    fun cerrarModalPermisos() = _uiState.update { it.copy(mostrarModalPermisos = false) }
    fun actualizarEstadoPermisos(camara: Boolean, ubicacion: Boolean) {
        _uiState.update {
            it.copy(
                permisoCamaraConcedido = camara,
                permisoUbicacionConcedido = ubicacion
            )
        }
    }

    // ── Ayuda y soporte ──────────────────────────────────────────────────────

    fun abrirModalAyuda() = _uiState.update { it.copy(mostrarModalAyuda = true) }
    fun cerrarModalAyuda() = _uiState.update { it.copy(mostrarModalAyuda = false) }

    // ── Cerrar Sesión ────────────────────────────────────────────────────────

    fun abrirModalConfirmarCerrarSesion() = _uiState.update { it.copy(mostrarModalConfirmarCerrarSesion = true) }
    fun cerrarModalConfirmarCerrarSesion() = _uiState.update { it.copy(mostrarModalConfirmarCerrarSesion = false) }

    fun solicitarCerrarSesion() {
        _uiState.update { it.copy(mostrarModalConfirmarCerrarSesion = true) }
    }

    fun confirmarCerrarSesion() {
        _uiState.update { it.copy(mostrarModalConfirmarCerrarSesion = false) }
        viewModelScope.launch {
            _eventos.emit(PerfilEvento.CerrarSesionSolicitado)
        }
    }
}
