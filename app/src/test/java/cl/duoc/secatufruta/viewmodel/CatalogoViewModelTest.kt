package cl.duoc.secatufruta.viewmodel

import cl.duoc.secatufruta.data.model.ProductoEntity
import cl.duoc.secatufruta.data.repository.ProductoRepository
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogoViewModelTest {

    private lateinit var repository: ProductoRepository
    private lateinit var viewModel: CatalogoViewModel
    private val testDispatcher = StandardTestDispatcher()

    private val productosEjemplo = listOf(
        ProductoEntity(id = 1, nombre = "Almendras Naturales", categoria = "Frutos secos", precio = 2990, stock = 10, codigoQr = "QR-ALM-01"),
        ProductoEntity(id = 2, nombre = "Nueces Mariposa", categoria = "Frutos secos", precio = 3490, stock = 5, codigoQr = "QR-NUE-02"),
        ProductoEntity(id = 3, nombre = "Semillas de Chía", categoria = "Semillas", precio = 2290, stock = 15, codigoQr = "QR-CHI-03")
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
        coEvery { repository.productos } returns flowOf(productosEjemplo)
        viewModel = CatalogoViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `carga inicial expone productos y filtrados completos`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.productos.collect() }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.productosFiltrados.collect() }
        advanceUntilIdle()

        viewModel.productos.value shouldHaveSize 3
        viewModel.productosFiltrados.value shouldHaveSize 3
    }

    @Test
    fun `filtrado por categoria muestra unicamente los productos de esa categoria`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.productos.collect() }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.productosFiltrados.collect() }
        advanceUntilIdle()

        viewModel.onCategoriaChange("Semillas")
        advanceUntilIdle()

        viewModel.uiState.value.categoriaFiltro shouldBe "Semillas"
        val filtrados = viewModel.productosFiltrados.value
        filtrados shouldHaveSize 1
        filtrados.first().nombre shouldBe "Semillas de Chía"
    }

    @Test
    fun `filtrado por texto busca coincidencias en el nombre`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.productos.collect() }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.productosFiltrados.collect() }
        advanceUntilIdle()

        viewModel.onBusquedaChange("nueces")
        advanceUntilIdle()

        viewModel.uiState.value.busqueda shouldBe "nueces"
        val filtrados = viewModel.productosFiltrados.value
        filtrados shouldHaveSize 1
        filtrados.first().nombre shouldBe "Nueces Mariposa"
    }

    @Test
    fun `busqueda sin coincidencias retorna lista vacia`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.productos.collect() }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.productosFiltrados.collect() }
        advanceUntilIdle()

        viewModel.onBusquedaChange("inexistente")
        advanceUntilIdle()

        viewModel.productosFiltrados.value.shouldBeEmpty()
    }

    @Test
    fun `seleccion de producto actualiza productoSeleccionado`() = runTest {
        viewModel.uiState.value.productoSeleccionado.shouldBeNull()

        val prod = productosEjemplo.first()
        viewModel.seleccionarProducto(prod)

        viewModel.uiState.value.productoSeleccionado.shouldNotBeNull()
        viewModel.uiState.value.productoSeleccionado?.id shouldBe 1
    }
}
