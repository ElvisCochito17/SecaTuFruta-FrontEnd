package cl.duoc.secatufruta.utils

import retrofit2.HttpException
import java.io.IOException

sealed interface ResultadoApi<out T> {
    data object Cargando : ResultadoApi<Nothing>
    data class Exito<out T>(val datos: T) : ResultadoApi<T>
    data class Error(val mensaje: String, val codigoHttp: Int? = null) : ResultadoApi<Nothing>
}

/**
 * Función auxiliar para ejecutar llamadas de red de forma segura sin interrumpir el flujo de la aplicación.
 */
suspend fun <T> ejecutarLlamadaSegura(llamada: suspend () -> T): ResultadoApi<T> {
    return try {
        val respuesta = llamada()
        ResultadoApi.Exito(respuesta)
    } catch (e: HttpException) {
        val codigo = e.code()
        val mensaje = when (codigo) {
            400 -> "Solicitud inválida. Revisa los datos ingresados."
            401 -> "Credenciales inválidas o sesión expirada."
            403 -> "Acceso denegado."
            404 -> "Recurso no encontrado en el servidor."
            500 -> "Error interno del servidor. Inténtalo más tarde."
            else -> "Error en el servidor ($codigo): ${e.message()}"
        }
        ResultadoApi.Error(mensaje = mensaje, codigoHttp = codigo)
    } catch (e: IOException) {
        ResultadoApi.Error(
            mensaje = "No se pudo conectar con el servidor. Verifica tu conexión a internet o el estado del backend."
        )
    } catch (e: Exception) {
        ResultadoApi.Error(mensaje = e.message ?: "Ocurrió un error inesperado.")
    }
}
