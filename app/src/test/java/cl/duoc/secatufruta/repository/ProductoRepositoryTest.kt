package cl.duoc.secatufruta.repository

import cl.duoc.secatufruta.data.local.OylDao
import cl.duoc.secatufruta.data.model.ProductoEntity
import cl.duoc.secatufruta.data.remote.ApiService
import cl.duoc.secatufruta.data.remote.dto.ProductoDto
import cl.duoc.secatufruta.data.repository.ProductoRepository
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.io.IOException

class ProductoRepositoryTest {

    private lateinit var dao: OylDao
    private lateinit var api: ApiService
    private lateinit var repository: ProductoRepository

    @Before
    fun setUp() {
        dao = mockk<OylDao>(relaxed = true)
        api = mockk<ApiService>(relaxed = true)
        every { dao.obtenerProductos() } returns flowOf(emptyList())
        repository = ProductoRepository(dao, api)
    }

    @Test
    fun `al sincronizar con API guarda productos en Room correctamente`() = runTest {
        val dtos = listOf(
            ProductoDto(
                id = 1,
                nombre = "Almendras",
                categoria = "Frutos secos",
                precio = 2990,
                stock = 20,
                formato = "250 gr",
                codigoQr = "QR-ALM-01",
                imagenUri = ""
            )
        )
        coEvery { api.getProductos() } returns dtos

        repository.sincronizarConBackend()

        coVerify(exactly = 1) { dao.reemplazarCatalogo(any()) }
    }

    @Test
    fun `ante IOException no modifica catalogo local y propaga error`() = runTest {
        coEvery { api.getProductos() } throws IOException("Error de conexión con el backend")

        // No debe lanzar excepción
        repository.sincronizarConBackend()

        coVerify(exactly = 0) { dao.reemplazarCatalogo(any()) }
    }

    @Test
    fun `obtener productos consulta el flow desde Room`() = runTest {
        val listaLocal = listOf(
            ProductoEntity(
                id = 1,
                nombre = "Nueces",
                categoria = "Frutos secos",
                precio = 3490,
                stock = 15,
                codigoQr = "QR-NUE-01"
            )
        )
        every { dao.obtenerProductos() } returns flowOf(listaLocal)
        val repoConDatos = ProductoRepository(dao, api)

        val resultado = repoConDatos.productos.first()

        resultado.shouldHaveSize(1)
        resultado.first().nombre shouldBe "Nueces"
    }

    @Test
    fun `resolverProductoDesdeQr identifica producto existente`() {
        val lista = listOf(
            ProductoEntity(id = 1, nombre = "Almendras Naturales", categoria = "Frutos secos", precio = 2990, stock = 10, codigoQr = "QR-ALM-01"),
            ProductoEntity(id = 2, nombre = "Nueces Mariposa", categoria = "Frutos secos", precio = 3490, stock = 8, codigoQr = "QR-NUE-02")
        )

        val encontrado = repository.resolverProductoDesdeQr("QR-NUE-02", lista)

        encontrado.shouldNotBeNull()
        encontrado.id shouldBe 2
        encontrado.nombre shouldBe "Nueces Mariposa"
    }
    @Test
    fun `crear sin servidor no escribe en Room`() = runTest {
        coEvery { api.crearProducto(any()) } throws IOException("Sin conexión")
        (runCatching { repository.crearProducto("Prueba", "Frutos secos", 100, 5, "") }.exceptionOrNull() is IOException) shouldBe true
        coVerify(exactly = 0) { dao.guardarProducto(any()) }
    }

    @Test
    fun `editar sin servidor no escribe en Room`() = runTest {
        coEvery { api.actualizarStockPrecio(any(), any()) } throws IOException("Sin conexión")
        (runCatching { repository.actualizarStockPrecio(13, 5, 100) }.exceptionOrNull() is IOException) shouldBe true
        coVerify(exactly = 0) { dao.guardarProducto(any()) }
        coVerify(exactly = 0) { dao.actualizarStockPrecio(any(), any(), any()) }
    }

    @Test
    fun `eliminar con HTTP fallido no borra en Room`() = runTest {
        coEvery { api.eliminarProducto(13) } returns retrofit2.Response.error(503, okhttp3.ResponseBody.create(null, "No disponible"))
        (runCatching { repository.eliminarProducto(13) }.exceptionOrNull() is retrofit2.HttpException) shouldBe true
        coVerify(exactly = 0) { dao.eliminarProducto(any()) }
    }

}
