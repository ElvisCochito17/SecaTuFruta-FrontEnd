package cl.duoc.secatufruta.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.secatufruta.data.model.UsuarioEntity
import cl.duoc.secatufruta.ui.components.ImagenProducto
import cl.duoc.secatufruta.ui.theme.FondoCrema
import cl.duoc.secatufruta.ui.theme.VerdeOyl
import cl.duoc.secatufruta.ui.theme.VerdePastel
import cl.duoc.secatufruta.viewmodel.CarritoViewModel
import cl.duoc.secatufruta.viewmodel.CatalogoViewModel

@Composable
fun CarritoScreen(
    carritoVm: CarritoViewModel,
    catalogoVm: CatalogoViewModel,
    usuario: UsuarioEntity,
    onIrAPedidos: () -> Unit
) {
    val carritoState by carritoVm.uiState.collectAsState()
    val items by carritoVm.obtenerCarrito(usuario.correo).collectAsState(initial = emptyList())
    val productos by catalogoVm.productos.collectAsState()

    LaunchedEffect(carritoState.pedidoConfirmado) {
        if (carritoState.pedidoConfirmado) {
            // La pantalla de confirmación se muestra a continuación
        }
    }

    if (carritoState.pedidoConfirmado) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(FondoCrema)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(shape = CircleShape, color = VerdePastel, modifier = Modifier.size(110.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("📦", fontSize = 54.sp)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("¡Pedido confirmado!", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = VerdeOyl)
            Text("Tu pedido ha sido recibido y el stock fue reservado.", color = Color.Gray, fontSize = 14.sp)

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("Estado inicial:", color = Color.Gray)
                        Text("Pendiente de Validación", fontWeight = FontWeight.Bold, color = VerdeOyl)
                    }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("Modalidad:", color = Color.Gray)
                        Text("Retiro en tienda / Despacho", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    carritoVm.resetConfirmacionPedido()
                    onIrAPedidos()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl)
            ) {
                Text("Ver mis pedidos", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
        return
    }

    val subtotal = carritoVm.subtotal(items)
    val despacho = carritoVm.despacho(items)
    val total = carritoVm.total(items)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoCrema)
            .padding(16.dp)
    ) {
        Text("Mi Carrito (${items.size})", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = VerdeOyl)
        Spacer(modifier = Modifier.height(12.dp))

        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🛒", fontSize = 48.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Tu carrito está vacío", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("Agrega frutos secos desde el catálogo", color = Color.Gray, fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(14.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val prod = productos.find { it.id == item.productoId }
                                val imagenUri = prod?.imagenUri ?: ""
                                ImagenProducto(
                                    imagenUri = imagenUri,
                                    contentDescription = item.nombreProducto,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(item.nombreProducto, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text("Cant: ${item.cantidad}", fontSize = 12.sp, color = Color.Gray)
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "$${item.precioUnitario * item.cantidad}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = VerdeOyl
                                )
                                IconButton(
                                    onClick = { carritoVm.eliminarDelCarrito(item) },
                                    enabled = !carritoState.cargando
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Eliminar producto",
                                        tint = Color(0xFFD32F2F)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Resumen", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("Subtotal", color = Color.Gray)
                        Text("$$subtotal", fontWeight = FontWeight.SemiBold)
                    }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("Despacho", color = Color.Gray)
                        Text("$$despacho", fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("Total", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Text("$$total", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = VerdeOyl)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            carritoVm.confirmarPedido(
                                correo = usuario.correo,
                                items = items,
                                catalogoActual = productos
                            )
                        },
                        enabled = !carritoState.cargando,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl)
                    ) {
                        if (carritoState.cargando) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Continuar compra", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}
