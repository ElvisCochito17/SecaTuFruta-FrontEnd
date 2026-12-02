package cl.duoc.secatufruta.data.repository

import cl.duoc.secatufruta.data.local.OylDao
import cl.duoc.secatufruta.data.model.ProductoEntity
import cl.duoc.secatufruta.data.model.UsuarioEntity
import cl.duoc.secatufruta.data.remote.ApiService
import cl.duoc.secatufruta.data.remote.dto.ActualizarUsuarioRequest
import cl.duoc.secatufruta.data.remote.dto.LoginRequest
import cl.duoc.secatufruta.data.remote.dto.RegistroRequest
import cl.duoc.secatufruta.data.remote.mapper.toEntity
import cl.duoc.secatufruta.utils.ResultadoApi
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

class AuthRepository(
    private val dao: OylDao,
    private val api: ApiService
) {

    // ── Autenticación ────────────────────────────────────────────────────────

    suspend fun login(correo: String, password: String): UsuarioEntity? {
        val correoLimpio = correo.trim()
        val passLimpia = password.trim()

        return try {
            val dto = api.login(LoginRequest(correoLimpio, passLimpia))
            val entidad = dto.toEntity()
            dao.registrarUsuario(entidad)
            entidad
        } catch (e: HttpException) {
            if (e.code() == 401) null else throw e
        }
    }

    suspend fun registrarCliente(
        nombre: String,
        correo: String,
        password: String,
        telefono: String,
        direccion: String
    ): UsuarioEntity {
        val nuevo = UsuarioEntity(
            correo = correo.trim(),
            nombre = nombre.trim(),
            password = password.trim(),
            telefono = telefono.trim(),
            direccion = direccion.trim(),
            rol = "CLIENTE"
        )

        val dto = api.registrar(
            RegistroRequest(
                correo = nuevo.correo,
                nombre = nuevo.nombre,
                password = nuevo.password,
                telefono = nuevo.telefono,
                direccion = nuevo.direccion,
                rol = nuevo.rol
            )
        )
        val entidad = dto.toEntity()
        dao.registrarUsuario(entidad)
        return entidad
    }

    // ── Perfil ───────────────────────────────────────────────────────────────

    suspend fun actualizarPerfil(
        usuarioActual: UsuarioEntity,
        nombre: String,
        telefono: String,
        direccion: String
    ): ResultadoApi<UsuarioEntity> {
        val req = ActualizarUsuarioRequest(
            nombre = nombre.trim(),
            telefono = telefono.trim(),
            direccion = direccion.trim()
        )

        return try {
            val dto = api.actualizarUsuario(
                correo = usuarioActual.correo,
                body = req
            )
            val entidadActualizada = dto.toEntity()
            dao.registrarUsuario(entidadActualizada)
            ResultadoApi.Exito(entidadActualizada)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val mensajeError = when (e) {
                is java.io.IOException -> "Error de red: No se pudo conectar con el servidor. Verifica tu conexión."
                is retrofit2.HttpException -> "Error en el servidor (${e.code()}): ${e.message()}"
                else -> "Error de red al actualizar el perfil: ${e.message ?: "Desconocido"}"
            }
            ResultadoApi.Error(mensajeError)
        }
    }

    // ── Precarga y datos iniciales de prueba (Caso de estudio OYL) ────────────

    @Suppress("UNUSED_PARAMETER")
    suspend fun precargarDatosIniciales(productos: List<ProductoEntity>) {
        // Los usuarios se crean en el backend, nunca localmente.
    }

    // ── Consumo de Microservicio / API remota ────────────────────────────────

    suspend fun obtenerDatosRemotos() = api.getPosts()
}
