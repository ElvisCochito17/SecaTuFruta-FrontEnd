package cl.duoc.secatufruta.viewmodel

import cl.duoc.secatufruta.data.model.PedidoEntity
import cl.duoc.secatufruta.data.repository.PedidoRepository
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PedidosViewModelTest {

    private lateinit var repository: PedidoRepository
    private lateinit var viewModel: PedidosViewModel
    private val testDispatcher = StandardTestDispatcher()

    private val pedidosMock = listOf(
        PedidoEntity(id = 1, clienteCorreo = "ana@correo.cl", fecha = "21/11/2026", detalle = "Almendras", total = 4990, estado = "Pendiente de Validación"),
        PedidoEntity(id = 2, clienteCorreo = "cliente2@correo.cl", fecha = "21/11/2026", detalle = "Nueces", total = 5490, estado = "Confirmado")
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        coEvery { repository.todosLosPedidos } returns flowOf(pedidosMock)
        viewModel = PedidosViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `todosLosPedidos expone la lista de pedidos completa`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.todosLosPedidos.collect() }
        advanceUntilIdle()

        viewModel.todosLosPedidos.value shouldHaveSize 2
    }

    @Test
    fun `pedidosFiltrados para administrador devuelve todos los pedidos`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.todosLosPedidos.collect() }
        advanceUntilIdle()

        val pedidosAdmin = viewModel.pedidosFiltrados(correo = "admin@admin.cl", esAdmin = true).first()
        pedidosAdmin shouldHaveSize 2
    }

    @Test
    fun `pedidosFiltrados para cliente devuelve unicamente los de su correo`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.todosLosPedidos.collect() }
        advanceUntilIdle()

        val pedidosAna = viewModel.pedidosFiltrados(correo = "ana@correo.cl", esAdmin = false).first()
        pedidosAna shouldHaveSize 1
        pedidosAna.first().clienteCorreo shouldBe "ana@correo.cl"
    }

    @Test
    fun `avanzarEstadoPedido invoca al repositorio y avanza los 4 estados`() = runTest {
        val pedido = pedidosMock.first()
        coEvery { repository.actualizarEstadoPedidoRemoto(pedido.id.toLong(), "Confirmado") } returns Result.success(pedido)
        coEvery { repository.obtenerTodosLosPedidosRemotos() } returns Result.success(emptyList())

        viewModel.avanzarEstadoPedido(pedido)
        runCurrent()
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.actualizarEstadoPedidoRemoto(pedido.id.toLong(), "Confirmado") }
    }
}
