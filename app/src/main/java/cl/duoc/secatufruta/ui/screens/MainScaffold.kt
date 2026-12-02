package cl.duoc.secatufruta.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.secatufruta.data.model.UsuarioEntity
import cl.duoc.secatufruta.ui.theme.VerdeOyl
import cl.duoc.secatufruta.ui.theme.VerdePastel
import cl.duoc.secatufruta.viewmodel.AuthViewModel
import cl.duoc.secatufruta.viewmodel.CarritoEvento
import cl.duoc.secatufruta.viewmodel.CarritoViewModel
import cl.duoc.secatufruta.viewmodel.CatalogoViewModel
import cl.duoc.secatufruta.viewmodel.CatalogoEvento
import cl.duoc.secatufruta.viewmodel.MapaViewModel
import cl.duoc.secatufruta.viewmodel.PedidosViewModel
import cl.duoc.secatufruta.viewmodel.PerfilViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(
    authVm: AuthViewModel,
    catalogoVm: CatalogoViewModel,
    carritoVm: CarritoViewModel,
    pedidosVm: PedidosViewModel,
    perfilVm: PerfilViewModel,
    mapaVm: MapaViewModel,
    usuario: UsuarioEntity,
    onLogout: () -> Unit
) {
    var tabActual by remember { mutableStateOf("catalogo") }
    val esAdmin = usuario.rol.equals("ADMIN", ignoreCase = true) ||
            usuario.rol.equals("ADMINISTRADOR", ignoreCase = true)
    val carritoItems by carritoVm.obtenerCarrito(usuario.correo).collectAsState(initial = emptyList())
    val catalogoUiState by catalogoVm.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(catalogoVm) {
        catalogoVm.eventos.collect { evento ->
            val mensaje = when (evento) {
                is CatalogoEvento.MostrarMensaje -> evento.mensaje
                is CatalogoEvento.ProductoGuardado -> "Producto guardado: ${evento.nombre}"
            }
            Toast.makeText(context, mensaje, Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(tabActual) {
        if (tabActual == "catalogo") catalogoVm.refrescarCatalogo()
    }

    LaunchedEffect(carritoVm) {
        carritoVm.eventos.collect { evento ->
            when (evento) {
                is CarritoEvento.MostrarMensaje -> {
                    Toast.makeText(context, evento.mensaje, Toast.LENGTH_SHORT).show()
                }
                is CarritoEvento.PedidoExitoso -> {
                    Toast.makeText(context, evento.mensaje, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Si hay producto seleccionado → Pantalla de Detalle
    catalogoUiState.productoSeleccionado?.let { prod ->
        DetalleProductoScreen(
            prod = prod,
            catalogoVm = catalogoVm,
            carritoVm = carritoVm,
            usuario = usuario,
            onVolver = { catalogoVm.seleccionarProducto(null) }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                title = {
                    Column {
                        Text(
                            "¡Hola, ${usuario.nombre.split(" ").firstOrNull() ?: ""}!",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = VerdeOyl
                        )
                        Text(
                            if (esAdmin) "Panel Administrador • Sucursal OYL" else "Qué bueno verte de nuevo",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                },
                actions = {
                    if (!esAdmin) {
                        BadgedBox(
                            badge = {
                                if (carritoItems.isNotEmpty()) {
                                    Badge(containerColor = Color.Red) { Text("${carritoItems.size}") }
                                }
                            },
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = VerdePastel,
                                modifier = Modifier.size(42.dp)
                            ) {
                                IconButton(onClick = { tabActual = "carrito" }) {
                                    Icon(
                                        Icons.Default.ShoppingCart,
                                        contentDescription = "Carrito",
                                        tint = VerdeOyl
                                    )
                                }
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 8.dp) {
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = VerdeOyl,
                    indicatorColor = VerdeOyl
                )
                NavigationBarItem(
                    selected = tabActual == "catalogo",
                    onClick = { tabActual = "catalogo" },
                    icon = { Icon(Icons.Default.Home, null) },
                    label = { Text("Inicio") },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = tabActual == "mapa",
                    onClick = { tabActual = "mapa" },
                    icon = { Icon(Icons.Default.LocationOn, null) },
                    label = { Text("Mapa") },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = tabActual == "qr",
                    onClick = { tabActual = "qr" },
                    icon = { Icon(Icons.Default.QrCodeScanner, null) },
                    label = { Text("Escanear") },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = tabActual == "pedidos",
                    onClick = { tabActual = "pedidos" },
                    icon = { Icon(Icons.Default.ReceiptLong, null) },
                    label = { Text("Pedidos") },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = tabActual == "perfil",
                    onClick = { tabActual = "perfil" },
                    icon = { Icon(Icons.Default.Person, null) },
                    label = { Text("Perfil") },
                    colors = navColors
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when (tabActual) {
                "catalogo" -> CatalogoYAdminScreen(
                    catalogoVm = catalogoVm,
                    carritoVm = carritoVm,
                    usuario = usuario,
                    esAdmin = esAdmin
                )
                "mapa" -> MapaTiendasScreen(mapaVm = mapaVm)
                "qr" -> EscanerQrYCamaraScreen(
                    catalogoVm = catalogoVm,
                    carritoVm = carritoVm,
                    usuario = usuario,
                    esAdmin = esAdmin,
                    onVerDetalle = { productoId ->
                        val prod = catalogoVm.productos.value.find { it.id == productoId }
                        prod?.let { catalogoVm.seleccionarProducto(it) }
                    }
                )
                "carrito" -> CarritoScreen(
                    carritoVm = carritoVm,
                    catalogoVm = catalogoVm,
                    usuario = usuario,
                    onIrAPedidos = { tabActual = "pedidos" }
                )
                "pedidos" -> HistorialPedidosScreen(
                    pedidosVm = pedidosVm,
                    usuario = usuario,
                    esAdmin = esAdmin
                )
                "perfil" -> PerfilScreen(
                    authVm = authVm,
                    perfilVm = perfilVm,
                    onLogout = onLogout
                )
            }
        }
    }
}
