package cl.duoc.secatufruta.data.remote

import cl.duoc.secatufruta.data.remote.dto.*
import retrofit2.http.*

data class MicroservicioPost(
    val userId: Int,
    val id: Int,
    val title: String,
    val body: String
)

interface ApiService {

    // ── Autenticación y Usuarios ─────────────────────────────────────────────
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): UsuarioDto

    @POST("auth/registro")
    suspend fun registrar(@Body body: RegistroRequest): UsuarioDto

    @PUT("usuarios/{correo}")
    suspend fun actualizarUsuario(
        @Path("correo") correo: String,
        @Body body: ActualizarUsuarioRequest
    ): UsuarioDto

    // ── Productos y Catálogo ─────────────────────────────────────────────────
    @GET("productos")
    suspend fun getProductos(): List<ProductoDto>

    @POST("productos")
    suspend fun crearProducto(@Body body: CrearProductoRequest): ProductoDto

    @PUT("productos/{id}")
    suspend fun actualizarStockPrecio(
        @Path("id") id: Int,
        @Body body: ActualizarStockPrecioRequest
    ): ProductoDto

    @DELETE("productos/{id}")
    suspend fun eliminarProducto(@Path("id") id: Int): retrofit2.Response<Unit>

    // ── Pedidos ──────────────────────────────────────────────────────────────
    @GET("pedidos")
    suspend fun getPedidos(): List<PedidoDto>

    @GET("pedidos")
    suspend fun obtenerTodosLosPedidos(): retrofit2.Response<List<PedidoDto>>

    @GET("pedidos/cliente/{correo}")
    suspend fun getPedidosCliente(@Path("correo") correo: String): List<PedidoDto>

    @POST("pedidos")
    suspend fun crearPedido(@Body body: CrearPedidoRequest): PedidoDto

    @PATCH("pedidos/{id}/estado")
    suspend fun actualizarEstadoPedido(
        @Path("id") id: Int,
        @Body body: ActualizarEstadoPedidoRequest
    ): PedidoDto

    @PATCH("pedidos/{id}/estado")
    suspend fun actualizarEstadoPedido(
        @Path("id") id: Long,
        @Body request: ActualizarEstadoPedidoRequest
    ): retrofit2.Response<PedidoDto>

    // ── Sucursales y Puntos de Retiro ────────────────────────────────────────
    @GET("sucursales")
    suspend fun getSucursales(): List<SucursalDto>

    // ── Endpoint demo JsonPlaceholder (mantenido para pruebas de microservicio) ─
    @GET("posts")
    suspend fun getPosts(): List<MicroservicioPost>
}
