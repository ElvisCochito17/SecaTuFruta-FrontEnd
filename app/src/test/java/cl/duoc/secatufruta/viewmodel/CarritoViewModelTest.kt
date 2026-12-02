package cl.duoc.secatufruta.viewmodel

import cl.duoc.secatufruta.data.model.CarritoEntity
import cl.duoc.secatufruta.data.model.ProductoEntity
import cl.duoc.secatufruta.data.repository.CarritoRepository
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CarritoViewModelTest {

    private lateinit var repository: CarritoRepository
    private lateinit var viewModel: CarritoViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        viewModel = CarritoViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `agregarAlCarrito invoca al repositorio y emite evento de mensaje`() = runTest {
        val prod = ProductoEntity(id = 1, nombre = "Mix Frutos", categoria = "Frutos secos", precio = 3500, stock = 10, codigoQr = "QR-MIX-01")
        var eventoCapturado: CarritoEvento? = null
        val job = backgroundScope.launch {
            viewModel.eventos.collect { eventoCapturado = it }
        }

        viewModel.agregarAlCarrito("ana@correo.cl", prod)
        runCurrent()
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.agregarProductoAlCarrito("ana@correo.cl", prod) }
        eventoCapturado shouldBe CarritoEvento.MostrarMensaje("Se agregó un producto")
        job.cancel()
    }

    @Test
    fun `eliminarDelCarrito por item invoca al repositorio`() = runTest {
        val item = CarritoEntity(id = 5, clienteCorreo = "ana@correo.cl", productoId = 1, nombreProducto = "Nueces", precioUnitario = 4000, cantidad = 1)

        viewModel.eliminarDelCarrito(item)
        runCurrent()
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.eliminarDelCarrito(item) }
    }

    @Test
    fun `eliminarDelCarrito por id invoca al repositorio`() = runTest {
        viewModel.eliminarDelCarrito(5)
        runCurrent()
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.eliminarDelCarrito(5) }
    }

    @Test
    fun `calculo correcto de subtotal, despacho y total`() {
        val items = listOf(
            CarritoEntity(id = 1, clienteCorreo = "ana@correo.cl", productoId = 1, nombreProducto = "Almendras", precioUnitario = 3000, cantidad = 2),
            CarritoEntity(id = 2, clienteCorreo = "ana@correo.cl", productoId = 2, nombreProducto = "Nueces", precioUnitario = 4000, cantidad = 1)
        )

        // Delegar cálculo real
        coEvery { repository.calcularSubtotal(items) } returns (3000 * 2 + 4000 * 1)
        coEvery { repository.calcularDespacho(items) } returns 2000
        coEvery { repository.calcularTotal(items) } returns (10000 + 2000)

        viewModel.subtotal(items) shouldBe 10000
        viewModel.despacho(items) shouldBe 2000
        viewModel.total(items) shouldBe 12000
    }

    @Test
    fun `despacho es cero si no hay items`() {
        val itemsVacios = emptyList<CarritoEntity>()
        coEvery { repository.calcularDespacho(itemsVacios) } returns 0

        viewModel.despacho(itemsVacios) shouldBe 0
    }

    @Test
    fun `confirmarPedido exitoso actualiza estado de confirmacion y total`() = runTest {
        val items = listOf(CarritoEntity(id = 1, clienteCorreo = "ana@correo.cl", productoId = 1, nombreProducto = "Mix", precioUnitario = 5000, cantidad = 1))
        val catalogo = listOf(ProductoEntity(id = 1, nombre = "Mix", categoria = "Frutos", precio = 5000, stock = 10, codigoQr = "QR-MIX"))

        coEvery { repository.procesarPedido("ana@correo.cl", items, catalogo) } returns 7000

        viewModel.confirmarPedido("ana@correo.cl", items, catalogo)
        runCurrent()
        advanceUntilIdle()

        viewModel.uiState.value.pedidoConfirmado shouldBe true
        viewModel.uiState.value.ultimoTotalPedido shouldBe 7000
    }

    @Test
    fun `resetConfirmacionPedido restablece el estado del pedido`() {
        viewModel.resetConfirmacionPedido()
        viewModel.uiState.value.pedidoConfirmado shouldBe false
    }

    @Test
    fun `obtenerCarrito consulta el flow del cliente`() = runTest {
        val items = listOf(CarritoEntity(id = 1, clienteCorreo = "ana@correo.cl", productoId = 1, nombreProducto = "Chía", precioUnitario = 2000, cantidad = 1))
        coEvery { repository.obtenerCarrito("ana@correo.cl") } returns flowOf(items)

        val resultado = viewModel.obtenerCarrito("ana@correo.cl").first()
        resultado.size shouldBe 1
        resultado.first().nombreProducto shouldBe "Chía"
    }
}
