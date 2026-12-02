package cl.duoc.secatufruta.repository

import cl.duoc.secatufruta.data.local.OylDao
import cl.duoc.secatufruta.data.model.PedidoEntity
import cl.duoc.secatufruta.data.remote.ApiService
import cl.duoc.secatufruta.data.remote.dto.PedidoDto
import cl.duoc.secatufruta.data.repository.PedidoRepository
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.io.IOException
import retrofit2.Response

class PedidoRepositoryTest {

    private lateinit var dao: OylDao
    private lateinit var api: ApiService
    private lateinit var repository: PedidoRepository

    @Before
    fun setUp() {
        dao = mockk<OylDao>(relaxed = true)
        api = mockk<ApiService>(relaxed = true)
        repository = PedidoRepository(dao, api)
    }

    @Test
    fun `avanzarEstado transiciona ordenadamente por los 4 estados`() = runTest {
        val p1 = PedidoEntity(id = 1, clienteCorreo = "ana@correo.cl", fecha = "21/11/2026", detalle = "Almendras", total = 5000, estado = "Pendiente de Validación")
        coEvery { api.actualizarEstadoPedido(1L, any()) } answers {
            Response.success(PedidoDto(1, p1.clienteCorreo, p1.fecha, p1.detalle, p1.total,
                secondArg<cl.duoc.secatufruta.data.remote.dto.ActualizarEstadoPedidoRequest>().nuevoEstado))
        }
        repository.avanzarEstado(p1) shouldBe "Confirmado"

        val p2 = p1.copy(estado = "Confirmado")
        repository.avanzarEstado(p2) shouldBe "Preparado"

        val p3 = p1.copy(estado = "Preparado")
        repository.avanzarEstado(p3) shouldBe "Entregado"

        val p4 = p1.copy(estado = "Entregado")
        repository.avanzarEstado(p4) shouldBe "Entregado"
    }

    @Test
    fun `sincronizarPedidos guarda en Room pedidos obtenidos de la API`() = runTest {
        val pedidosRemotos = listOf(
            PedidoDto(id = 10, clienteCorreo = "ana@correo.cl", fecha = "21/11/2026", detalle = "Mix", total = 8000, estado = "Confirmado")
        )
        coEvery { api.getPedidos() } returns pedidosRemotos

        repository.sincronizarPedidos()

        coVerify(exactly = 1) { dao.reemplazarPedidos(listOf(cl.duoc.secatufruta.data.model.PedidoEntity(10, "ana@correo.cl", "21/11/2026", "Mix", 8000, "Confirmado"))) }
    }

    @Test
    fun `ante IOException en sincronizarPedidos no lanza excepcion y mantiene persistencia local`() = runTest {
        coEvery { api.getPedidos() } throws IOException("Timeout de red")

        repository.sincronizarPedidos()

        coVerify(exactly = 0) { dao.reemplazarPedidos(any()) }
    }

    @Test
    fun `avanzarEstado ante falla de red no cambia estado local`() = runTest {
        val pedido = PedidoEntity(id = 5, clienteCorreo = "ana@correo.cl", fecha = "21/11/2026", detalle = "Nueces", total = 4000, estado = "Confirmado")
        coEvery { api.actualizarEstadoPedido(5L, any()) } throws IOException("Sin conexion")

        val error = runCatching { repository.avanzarEstado(pedido) }.exceptionOrNull()
        (error is IOException) shouldBe true
        coVerify(exactly = 0) { dao.cambiarEstadoPedido(any(), any()) }
        coVerify(exactly = 0) { dao.crearPedido(any()) }
    }
}
