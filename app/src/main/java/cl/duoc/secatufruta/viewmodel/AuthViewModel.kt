package cl.duoc.secatufruta.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.secatufruta.data.model.ProductoEntity
import cl.duoc.secatufruta.data.model.UsuarioEntity
import cl.duoc.secatufruta.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.io.IOException
import retrofit2.HttpException

import cl.duoc.secatufruta.utils.ValidationUtils

// ── UiState ──────────────────────────────────────────────────────────────────

data class AuthUiState(
    val usuarioActual: UsuarioEntity? = null,
    val nombreInput: String = "",
    val correoInput: String = "",
    val passInput: String = "",
    val telefonoInput: String = "+56912345678",
    val direccionInput: String = "Santiago, RM",
    val errorNombre: String? = null,
    val errorCorreo: String? = null,
    val errorPass: String? = null,
    val errorTelefono: String? = null,
    val errorDireccion: String? = null,
    val mensajeGlobal: String? = null,
    val cargando: Boolean = false
)

// ── Eventos One-Shot ─────────────────────────────────────────────────────────

sealed interface AuthEvento {
    data class LoginExitoso(val usuario: UsuarioEntity) : AuthEvento
    data class RegistroExitoso(val usuario: UsuarioEntity) : AuthEvento
    data class MensajeAlerta(val mensaje: String) : AuthEvento
    data object SesionCerrada : AuthEvento
}

// ── ViewModel ────────────────────────────────────────────────────────────────

class AuthViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _eventos = MutableSharedFlow<AuthEvento>()
    val eventos: SharedFlow<AuthEvento> = _eventos.asSharedFlow()

    val usuarioActual: UsuarioEntity? get() = _uiState.value.usuarioActual

    fun precargarUsuariosDemo(productosActuales: List<ProductoEntity>) {
        viewModelScope.launch {
            repository.precargarDatosIniciales(productosActuales)
        }
    }

    fun onNombreChange(valor: String) {
        val limpio = ValidationUtils.filtrarNombre(valor)
        _uiState.update {
            it.copy(
                nombreInput = limpio,
                errorNombre = ValidationUtils.validarNombre(limpio)
            )
        }
    }

    fun onCorreoChange(valor: String) {
        val limpio = valor.take(80)
        _uiState.update {
            it.copy(
                correoInput = limpio,
                errorCorreo = ValidationUtils.validarCorreo(limpio)
            )
        }
    }

    fun onPassChange(valor: String) {
        val limpio = valor.take(30)
        _uiState.update {
            it.copy(
                passInput = limpio,
                errorPass = ValidationUtils.validarPass(limpio)
            )
        }
    }

    fun onTelefonoChange(valor: String) {
        val limpio = ValidationUtils.filtrarTelefono(valor)
        _uiState.update {
            it.copy(
                telefonoInput = limpio,
                errorTelefono = ValidationUtils.validarTelefono(limpio)
            )
        }
    }

    fun onDireccionChange(valor: String) {
        val limpio = valor.take(100)
        _uiState.update {
            it.copy(
                direccionInput = limpio,
                errorDireccion = ValidationUtils.validarDireccion(limpio)
            )
        }
    }

    fun limpiarMensajeGlobal() =
        _uiState.update { it.copy(mensajeGlobal = null) }

    fun seleccionarRolDemo(rol: String) {
        val (correo, pass) = if (rol == "Cliente") {
            "ana@correo.cl" to "123456"
        } else {
            "admin@oyl.cl" to "admin123"
        }
        _uiState.update {
            it.copy(
                correoInput = correo,
                passInput = pass,
                errorCorreo = null,
                errorPass = null,
                mensajeGlobal = null
            )
        }
    }

    fun validarYLogin(onExito: ((UsuarioEntity) -> Unit)? = null) {
        val s = _uiState.value
        val errCorreo = if (!s.correoInput.contains("@")) "Correo inválido" else null
        val errPass = if (s.passInput.length < 4) "Contraseña muy corta" else null

        _uiState.update { it.copy(errorCorreo = errCorreo, errorPass = errPass) }
        if (errCorreo != null || errPass != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensajeGlobal = null) }
            try {
                val user = repository.login(s.correoInput, s.passInput)
                if (user != null) {
                    _uiState.update {
                        it.copy(
                            usuarioActual = user,
                            mensajeGlobal = null,
                            cargando = false
                        )
                    }
                    _eventos.emit(AuthEvento.LoginExitoso(user))
                    onExito?.invoke(user)
                } else {
                    val errorMsg = "El correo electrónico o la contraseña son incorrectos."
                    _uiState.update {
                        it.copy(
                            mensajeGlobal = errorMsg,
                            cargando = false
                        )
                    }
                    _eventos.emit(AuthEvento.MensajeAlerta(errorMsg))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(mensajeGlobal = mensajeDeError(e)) }
            } finally {
                _uiState.update { it.copy(cargando = false) }
            }
        }
    }

    fun validarYRegistrar(onExito: ((UsuarioEntity) -> Unit)? = null) {
        val s = _uiState.value
        val errNombre = ValidationUtils.validarNombre(s.nombreInput)
        val errCorreo = ValidationUtils.validarCorreo(s.correoInput)
        val errPass = ValidationUtils.validarPass(s.passInput)
        val errTel = ValidationUtils.validarTelefono(s.telefonoInput)
        val errDir = ValidationUtils.validarDireccion(s.direccionInput)

        _uiState.update {
            it.copy(
                errorNombre = errNombre,
                errorCorreo = errCorreo,
                errorPass = errPass,
                errorTelefono = errTel,
                errorDireccion = errDir
            )
        }
        if (errNombre != null || errCorreo != null || errPass != null || errTel != null || errDir != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensajeGlobal = null) }
            try {
                val nuevo = repository.registrarCliente(
                    nombre = s.nombreInput,
                    correo = s.correoInput,
                    password = s.passInput,
                    telefono = ValidationUtils.formatearTelefonoChile(s.telefonoInput),
                    direccion = s.direccionInput
                )
                _uiState.update { it.copy(usuarioActual = nuevo, cargando = false) }
                _eventos.emit(AuthEvento.RegistroExitoso(nuevo))
                onExito?.invoke(nuevo)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(mensajeGlobal = mensajeDeError(e)) }
            } finally {
                _uiState.update { it.copy(cargando = false) }
            }
        }
    }

    private fun mensajeDeError(e: Exception): String = when (e) {
        is IOException -> "No se pudo conectar con el servidor. Inténtalo nuevamente más tarde."
        is HttpException -> when (e.code()) {
            400 -> "El servidor rechazó los datos ingresados. Revísalos e inténtalo nuevamente."
            401 -> "El correo electrónico o la contraseña son incorrectos."
            403 -> "No tienes permiso para realizar esta operación."
            409 -> "Los datos ingresados generan un conflicto con un registro existente."
            502, 503, 504 -> "El servicio no está disponible temporalmente. Inténtalo nuevamente más tarde."
            in 500..599 -> "Ocurrió un error en el servidor. Inténtalo nuevamente más tarde."
            else -> "No se pudo completar la operación (HTTP ${e.code()})."
        }
        else -> "No se pudo completar la operación. Inténtalo nuevamente."
    }

    fun actualizarUsuario(usuario: UsuarioEntity?) =
        _uiState.update { it.copy(usuarioActual = usuario) }

    fun cerrarSesion() {
        _uiState.update { AuthUiState() }
        viewModelScope.launch {
            _eventos.emit(AuthEvento.SesionCerrada)
        }
    }
}
