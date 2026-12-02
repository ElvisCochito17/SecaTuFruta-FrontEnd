package cl.duoc.secatufruta.viewmodel

import cl.duoc.secatufruta.data.model.UsuarioEntity
import cl.duoc.secatufruta.data.repository.AuthRepository
import cl.duoc.secatufruta.utils.ResultadoApi
import cl.duoc.secatufruta.utils.ValidationUtils
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModelTest {

    private lateinit var repository: AuthRepository
    private lateinit var viewModel: PerfilViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        viewModel = PerfilViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `iniciarEdicion carga datos en el formulario`() {
        val usuario = UsuarioEntity("ana@correo.cl", "Ana Torres", "123456", "+56912345678", "Santiago", "CLIENTE")
        viewModel.iniciarEdicion(usuario)

        viewModel.uiState.value.modoEdicion shouldBe true
        viewModel.uiState.value.editNombreInput shouldBe "Ana Torres"
        viewModel.uiState.value.editTelefonoInput shouldBe "+56912345678"
        viewModel.uiState.value.editDireccionInput shouldBe "Santiago"
    }

    @Test
    fun `guardarCambios exitoso actualiza estado y emite evento`() = runTest {
        val usuarioActual = UsuarioEntity("ana@correo.cl", "Ana Torres", "123456", "+56912345678", "Santiago", "CLIENTE")
        val usuarioActualizado = usuarioActual.copy(nombre = "Ana Maria", telefono = "+56 9 9999 8888", direccion = "Providencia")
        val telFormateado = ValidationUtils.formatearTelefonoChile("+5699998888")

        coEvery {
            repository.actualizarPerfil(usuarioActual, "Ana Maria", telFormateado, "Providencia")
        } returns ResultadoApi.Exito(usuarioActualizado)

        viewModel.iniciarEdicion(usuarioActual)
        viewModel.onEditNombreChange("Ana Maria")
        viewModel.onEditTelefonoChange("+5699998888")
        viewModel.onEditDireccionChange("Providencia")

        var eventoRecibido: PerfilEvento? = null
        val job = backgroundScope.launch {
            viewModel.eventos.collect { eventoRecibido = it }
        }

        var callbackUsuario: UsuarioEntity? = null
        viewModel.guardarCambios(usuarioActual) { callbackUsuario = it }

        runCurrent()
        advanceUntilIdle()

        viewModel.uiState.value.modoEdicion shouldBe false
        callbackUsuario shouldBe usuarioActualizado
        eventoRecibido shouldBe PerfilEvento.MostrarMensaje("Perfil guardado con éxito.")
        coVerify(exactly = 1) {
            repository.actualizarPerfil(usuarioActual, "Ana Maria", telFormateado, "Providencia")
        }
        job.cancel()
    }

    @Test
    fun `guardarCambios con error de red emite evento de mensaje de error`() = runTest {
        val usuarioActual = UsuarioEntity("ana@correo.cl", "Ana Torres", "123456", "+56912345678", "Santiago", "CLIENTE")
        val telFormateado = ValidationUtils.formatearTelefonoChile("+5699998888")

        coEvery {
            repository.actualizarPerfil(usuarioActual, "Ana Maria", telFormateado, "Providencia")
        } returns ResultadoApi.Error("Error de red: No se pudo conectar con el servidor.")

        viewModel.iniciarEdicion(usuarioActual)
        viewModel.onEditNombreChange("Ana Maria")
        viewModel.onEditTelefonoChange("+5699998888")
        viewModel.onEditDireccionChange("Providencia")

        var mensajeError: String? = null
        val job = backgroundScope.launch {
            viewModel.eventos.collect { evento ->
                if (evento is PerfilEvento.MostrarMensaje) {
                    mensajeError = evento.mensaje
                }
            }
        }

        viewModel.guardarCambios(usuarioActual) {}

        runCurrent()
        advanceUntilIdle()

        mensajeError shouldBe "Error de red: No se pudo conectar con el servidor."
        job.cancel()
    }
}
