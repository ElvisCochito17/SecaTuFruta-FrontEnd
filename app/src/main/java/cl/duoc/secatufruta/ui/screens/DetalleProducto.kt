package cl.duoc.secatufruta.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.secatufruta.data.model.ProductoEntity
import cl.duoc.secatufruta.data.model.UsuarioEntity
import cl.duoc.secatufruta.ui.components.ImagenProducto
import cl.duoc.secatufruta.ui.theme.FondoCrema
import cl.duoc.secatufruta.ui.theme.VerdeOyl
import cl.duoc.secatufruta.ui.theme.VerdePastel
import cl.duoc.secatufruta.viewmodel.CarritoViewModel
import cl.duoc.secatufruta.viewmodel.CatalogoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleProductoScreen(
    prod: ProductoEntity,
    catalogoVm: CatalogoViewModel,
    carritoVm: CarritoViewModel,
    usuario: UsuarioEntity,
    onVolver: () -> Unit
) {
    val esAdmin = usuario.rol.equals("ADMIN", ignoreCase = true) ||
            usuario.rol.equals("ADMINISTRADOR", ignoreCase = true)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle del Producto", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(FondoCrema)
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ImagenProducto(
                    imagenUri = prod.imagenUri,
                    contentDescription = prod.nombre,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(24.dp))
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(prod.nombre, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Surface(color = VerdePastel, shape = RoundedCornerShape(50)) {
                        Text(
                            prod.formato,
                            color = VerdeOyl,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Categoría: ", color = Color.Gray, fontSize = 14.sp)
                    Text(prod.categoria, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Información y Calidad", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Producto natural seleccionado bajo estrictos estándares de calidad. Conserva todas sus propiedades nutricionales.",
                            fontSize = 13.sp,
                            color = Color.DarkGray
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Stock disponible: ${prod.stock} unidades",
                            fontSize = 13.sp,
                            color = VerdeOyl,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Precio:", fontSize = 14.sp, color = Color.Gray)
                    Text("$${prod.precio}", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = VerdeOyl)
                }
                if (!esAdmin) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            carritoVm.agregarAlCarrito(usuario.correo, prod)
                            catalogoVm.seleccionarProducto(null)
                            onVolver()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl)
                    ) {
                        Icon(Icons.Default.ShoppingCart, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Agregar al Carrito", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}
