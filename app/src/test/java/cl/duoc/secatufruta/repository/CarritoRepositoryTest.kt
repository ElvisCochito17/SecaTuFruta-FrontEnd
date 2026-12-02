package cl.duoc.secatufruta.repository

import cl.duoc.secatufruta.data.local.OylDao
import cl.duoc.secatufruta.data.model.CarritoEntity
import cl.duoc.secatufruta.data.remote.ApiService
import cl.duoc.secatufruta.data.remote.dto.CrearPedidoRequest
import cl.duoc.secatufruta.data.remote.dto.PedidoDto
import cl.duoc.secatufruta.data.repository.CarritoRepository
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class CarritoRepositoryTest {
    private val dao = mockk<OylDao>(relaxed = true)
    private val api = mockk<ApiService>()
    private val repo = CarritoRepository(dao, api, "test-instalacion")
    private val correo = "ana@correo.cl"
    private val items = listOf(CarritoEntity(1, correo, 2, "Nueces", 3490, 1))

    @Test fun compraSinRedNoModificaStockNiCarrito() = runTest {
        coEvery { api.crearPedido(any()) } throws IOException("Sin conexión")
        assertTrue(runCatching { repo.procesarPedido(correo, items, emptyList()) }.exceptionOrNull() is IOException)
        coVerify(exactly = 0) { dao.actualizarStockPrecio(any(), any(), any()) }
        coVerify(exactly = 0) { dao.guardarCompraConfirmada(any(), any()) }
        coVerify(exactly = 0) { dao.vaciarCarrito(any()) }
    }
    @Test fun reintentoConservaClaveYSoloGuardaRespuestaConfirmada() = runTest {
        val peticiones = mutableListOf<CrearPedidoRequest>()
        val dto = PedidoDto(9, correo, "01/12/2026", "1x Nueces", 5490, "Pendiente de Validación")
        coEvery { api.crearPedido(any()) } coAnswers {
            peticiones.add(firstArg())
            if (peticiones.size == 1) throw IOException("Sin conexión")
            dto
        }
        coEvery { api.getProductos() } returns emptyList()
        runCatching { repo.procesarPedido(correo, items, emptyList()) }
        assertEquals(5490, repo.procesarPedido(correo, items, emptyList()) ?: -1)
        assertNotNull(peticiones[0].claveSolicitud)
        assertEquals(peticiones[0].claveSolicitud, peticiones[1].claveSolicitud)
        coVerify(exactly = 1) { dao.guardarCompraConfirmada(any(), items) }
        coVerify(exactly = 0) { dao.actualizarStockPrecio(any(), any(), any()) }
    }
}
