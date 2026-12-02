package cl.duoc.secatufruta.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.secatufruta.data.model.PedidoEntity
import cl.duoc.secatufruta.data.model.UsuarioEntity
import cl.duoc.secatufruta.ui.theme.FondoCrema
import cl.duoc.secatufruta.ui.theme.VerdeOyl
import cl.duoc.secatufruta.ui.theme.VerdePastel
import cl.duoc.secatufruta.viewmodel.PedidoEvento
import cl.duoc.secatufruta.viewmodel.PedidosViewModel

@Composable
fun HistorialPedidosScreen(
    pedidosVm: PedidosViewModel,
    usuario: UsuarioEntity,
    esAdmin: Boolean
) {
    val context = LocalContext.current
    val pedidos by pedidosVm.pedidosFiltrados(
        correo = usuario.correo,
        esAdmin = esAdmin
    ).collectAsState(initial = emptyList())

    var pedidoACancelar by remember { mutableStateOf<PedidoEntity?>(null) }

    LaunchedEffect(usuario.correo) { pedidosVm.cargarPedidosAdmin() }

    LaunchedEffect(pedidosVm) {
        pedidosVm.eventos.collect { evento ->
            when (evento) {
                is PedidoEvento.MostrarMensaje -> {
                    Toast.makeText(context, evento.mensaje, Toast.LENGTH_SHORT).show()
                }
                is PedidoEvento.EstadoActualizado -> {}
            }
        }
    }

    pedidoACancelar?.let { pedToCancel ->
        AlertDialog(
            onDismissRequest = { pedidoACancelar = null },
            title = { Text("Cancelar Pedido", fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F)) },
            text = { Text("¿Estás seguro de cancelar este pedido (#00${pedToCancel.id})?") },
            confirmButton = {
                Button(
                    onClick = {
                        pedidoACancelar = null
                        pedidosVm.cancelarPedido(pedToCancel)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) { Text("Sí, cancelar") }
            },
            dismissButton = {
                TextButton(onClick = { pedidoACancelar = null }) { Text("Volver") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoCrema)
            .padding(16.dp)
    ) {
        Text(
            if (esAdmin) "Control de Pedidos (Admin)" else "Mis Pedidos",
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = VerdeOyl
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (pedidos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aún no hay pedidos registrados.", color = Color.Gray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(pedidos) { ped ->
                    val (bgEstado, txtEstado) = when (ped.estado) {
                        "Pendiente de Validación" -> Color(0xFFFFF3E0) to Color(0xFFE65100)
                        "Confirmado"             -> Color(0xFFE3F2FD) to Color(0xFF1565C0)
                        "Preparado"              -> Color(0xFFF3E5F5) to Color(0xFF6A1B9A)
                        "Cancelado"              -> Color(0xFFFFEBEE) to Color(0xFFC62828)
                        else                     -> Color(0xFFE8F5E9) to VerdeOyl
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = VerdePastel,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.ShoppingBag, null, tint = VerdeOyl)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Pedido #00${ped.id}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                        Text(ped.fecha, fontSize = 12.sp, color = Color.Gray)
                                    }
                                }
                                Surface(color = bgEstado, shape = RoundedCornerShape(50)) {
                                    Text(
                                        ped.estado,
                                        color = txtEstado,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Artículos: ${ped.detalle}", fontSize = 14.sp)
                            if (esAdmin) {
                                Text("Cliente: ${ped.clienteCorreo}", fontSize = 12.sp, color = Color.Gray)
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Total: $${ped.total}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    color = VerdeOyl
                                )
                                if (esAdmin && ped.estado != "Entregado" && ped.estado != "Cancelado") {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilledTonalButton(
                                            onClick = { pedidoACancelar = ped },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                                            ),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Default.Cancel, null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Cancelar", fontSize = 12.sp)
                                        }

                                        Button(
                                            onClick = { pedidosVm.avanzarEstadoPedido(ped) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Icon(Icons.Default.LocalShipping, null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Avanzar Estado", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
