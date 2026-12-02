package cl.duoc.secatufruta.viewmodel

import cl.duoc.secatufruta.data.model.UsuarioEntity
import cl.duoc.secatufruta.data.repository.AuthRepository
import cl.duoc.secatufruta.utils.ServidorNoDisponibleException
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private lateinit var repository: AuthRepository
    private lateinit var viewModel: AuthViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        viewModel = AuthViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `seleccionarRolDemo configura credenciales segun rol Cliente o Administrador`() {
        // Rol Cliente
        viewModel.seleccionarRolDemo("Cliente")
        viewModel.uiState.value.correoInput shouldBe "ana@correo.cl"
        viewModel.uiState.value.passInput shouldBe "123456"

        // Rol Administrador
        viewModel.seleccionarRolDemo("Administrador")
        viewModel.uiState.value.correoInput shouldBe "admin@oyl.cl"
        viewModel.uiState.value.passInput shouldBe "admin123"
    }

    @Test
    fun `inicio de sesion valido autentica al usuario y limpia errores`() = runTest {
        val userMock = UsuarioEntity(
            correo = "ana@correo.cl",
            nombre = "Ana Torres",
            password = "123456",
            telefono = "+56 9 1234 5678",
            direccion = "Santiago, RM",
            rol = "CLIENTE"
        )
        coEvery { repository.login("ana@correo.cl", "123456") } returns userMock

        viewModel.onCorreoChange("ana@correo.cl")
        viewModel.onPassChange("123456")

        var loginExitoso = false
        viewModel.validarYLogin { loginExitoso = true }

        runCurrent()
        advanceUntilIdle()

        loginExitoso shouldBe true
        viewModel.usuarioActual.shouldNotBeNull()
        viewModel.usuarioActual?.nombre shouldBe "Ana Torres"
        viewModel.usuarioActual?.rol shouldBe "CLIENTE"
        viewModel.uiState.value.mensajeGlobal.shouldBeNull()
    }

    @Test
    fun `rechazo de credenciales incorrectas muestra mensaje global de error`() = runTest {
        coEvery { repository.login(any(), any()) } returns null

        viewModel.onCorreoChange("erroneo@correo.cl")
        viewModel.onPassChange("passIncorrecta")

        var loginExitoso = false
        viewModel.validarYLogin { loginExitoso = true }

        runCurrent()
        advanceUntilIdle()

        loginExitoso shouldBe false
        viewModel.usuarioActual.shouldBeNull()
        viewModel.uiState.value.mensajeGlobal.shouldNotBeNull()
    }

    @Test
    fun `sin conexion al backend no inicia sesion y muestra el error`() = runTest {
        coEvery { repository.login(any(), any()) } throws ServidorNoDisponibleException("Sin conexión")

        viewModel.onCorreoChange("ana@correo.cl")
        viewModel.onPassChange("123456")

        var loginExitoso = false
        viewModel.validarYLogin { loginExitoso = true }

        runCurrent()
        advanceUntilIdle()

        loginExitoso shouldBe false
        viewModel.usuarioActual.shouldBeNull()
        viewModel.uiState.value.mensajeGlobal shouldBe "Sin conexión"
        viewModel.uiState.value.cargando shouldBe false
    }

    @Test
    fun `cerrar sesion limpia todos los campos de usuario y estado`() = runTest {
        viewModel.onCorreoChange("test@correo.cl")
        viewModel.onPassChange("1234")
        viewModel.actualizarUsuario(
            UsuarioEntity("test@correo.cl", "Test", "1234", "+56 9", "Santiago", "CLIENTE")
        )

        viewModel.cerrarSesion()
        runCurrent()
        advanceUntilIdle()

        viewModel.usuarioActual.shouldBeNull()
        viewModel.uiState.value.correoInput shouldBe ""
        viewModel.uiState.value.passInput shouldBe ""
    }
}
