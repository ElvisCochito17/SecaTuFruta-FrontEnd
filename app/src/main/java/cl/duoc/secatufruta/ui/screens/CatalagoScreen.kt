package cl.duoc.secatufruta.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.secatufruta.data.model.ProductoEntity
import cl.duoc.secatufruta.data.model.UsuarioEntity
import cl.duoc.secatufruta.ui.components.ImagenProducto
import cl.duoc.secatufruta.ui.theme.FondoCrema
import cl.duoc.secatufruta.ui.theme.VerdeOyl
import cl.duoc.secatufruta.viewmodel.CarritoViewModel
import cl.duoc.secatufruta.viewmodel.CatalogoViewModel
import java.io.File

@Composable
fun CatalogoYAdminScreen(
    catalogoVm: CatalogoViewModel,
    carritoVm: CarritoViewModel,
    usuario: UsuarioEntity,
    esAdmin: Boolean
) {
    val context = LocalContext.current
    val uiState by catalogoVm.uiState.collectAsState()
    val productosFiltrados by catalogoVm.productosFiltrados.collectAsState()
    var productoAEliminar by remember { mutableStateOf<ProductoEntity?>(null) }

    productoAEliminar?.let { prodToDelete ->
        AlertDialog(
            onDismissRequest = { productoAEliminar = null },
            title = { Text("Eliminar Producto", fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F)) },
            text = { Text("¿Estás seguro de que deseas eliminar '${prodToDelete.nombre}'?") },
            confirmButton = {
                Button(
                    enabled = !uiState.operando,
                    onClick = {
                        catalogoVm.eliminarProducto(prodToDelete.id)
                        productoAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { productoAEliminar = null }) { Text("Cancelar") }
            }
        )
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .background(FondoCrema)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        item(span = { GridItemSpan(2) }) {
            Column {
                // ── Banner ────────────────────────────────────────────────
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.horizontalGradient(colors = listOf(VerdeOyl, Color(0xFF43A047)))
                        )
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    if (esAdmin) "GESTIÓN EN TERRENO" else "100% NATURAL",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                if (esAdmin) "Control de Stock e Inventario" else "Compra saludable,\nvida mejor",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 24.sp
                            )
                        }
                        Text("🥜", fontSize = 48.sp)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // ── Búsqueda ──────────────────────────────────────────────
                OutlinedTextField(
                    value = uiState.busqueda,
                    onValueChange = catalogoVm::onBusquedaChange,
                    placeholder = { Text("Buscar almendras, nueces, semillas...") },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = VerdeOyl) },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // ── Chips de categoría ────────────────────────────────────
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(catalogoVm.categorias) { cat ->
                        val activo = uiState.categoriaFiltro == cat
                        FilterChip(
                            selected = activo,
                            onClick = { catalogoVm.onCategoriaChange(cat) },
                            label = {
                                Text(cat, fontWeight = if (activo) FontWeight.Bold else FontWeight.Normal)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VerdeOyl,
                                selectedLabelColor = Color.White
                            ),
                            shape = RoundedCornerShape(50)
                        )
                    }
                }

                if (esAdmin) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = catalogoVm::abrirModalNuevoProducto,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl)
                    ) {
                        Icon(Icons.Default.Add, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Nuevo Producto", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // ── Grilla de productos ───────────────────────────────────────────
        items(productosFiltrados) { prod ->
            ProductoGridCard(
                prod = prod,
                esAdmin = esAdmin,
                onCardClick = { catalogoVm.seleccionarProducto(prod) },
                onAddCart = { carritoVm.agregarAlCarrito(usuario.correo, prod) },
                onEditAdmin = { catalogoVm.iniciarEdicionProducto(prod) },
                onDeleteAdmin = { productoAEliminar = prod }
            )
        }
    }

    // ── Modal: nuevo producto ─────────────────────────────────────────────────
    if (uiState.mostrarModalNuevo) {
        val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { sourceUri ->
                try {
                    val inputStream = context.contentResolver.openInputStream(sourceUri)
                    val file = File(context.filesDir, "prod_${System.currentTimeMillis()}.jpg")
                    inputStream?.use { input ->
                        file.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    catalogoVm.onProdImagenChange(file.absolutePath)
                } catch (_: Exception) {}
            }
        }

        AlertDialog(
            onDismissRequest = catalogoVm::cerrarModalNuevoProducto,
            title = { Text("Registrar Nuevo Producto", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.errorOperacion?.let { Text(it, color = Color(0xFFD32F2F)) }
                    OutlinedTextField(
                        value = uiState.prodNombre,
                        onValueChange = catalogoVm::onProdNombreChange,
                        label = { Text("Nombre comercial") },
                        isError = uiState.errorProdNombre != null,
                        supportingText = { uiState.errorProdNombre?.let { Text(it) } }
                    )
                    OutlinedTextField(
                        value = uiState.prodPrecio,
                        onValueChange = catalogoVm::onProdPrecioChange,
                        label = { Text("Precio unitario ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = uiState.errorProdPrecio != null,
                        supportingText = { uiState.errorProdPrecio?.let { Text(it) } }
                    )
                    OutlinedTextField(
                        value = uiState.prodStock,
                        onValueChange = catalogoVm::onProdStockChange,
                        label = { Text("Stock disponible") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = uiState.errorProdStock != null,
                        supportingText = { uiState.errorProdStock?.let { Text(it) } }
                    )
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Seleccionar foto de galería")
                    }
                    ImagenProducto(
                        imagenUri = uiState.prodImagenUri,
                        contentDescription = "Foto producto",
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !uiState.operando,
                    onClick = { catalogoVm.validarYGuardarProducto(uiState.prodImagenUri) },
                    colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl)
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = catalogoVm::cerrarModalNuevoProducto) { Text("Cancelar") }
            }
        )
    }

    // ── Modal: edición de stock, precio e imagen (admin) ──────────────────────
    uiState.productoAEditar?.let { prod ->
        val editGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { sourceUri ->
                try {
                    val inputStream = context.contentResolver.openInputStream(sourceUri)
                    val file = File(context.filesDir, "prod_${System.currentTimeMillis()}.jpg")
                    inputStream?.use { input ->
                        file.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    catalogoVm.onEditImagenChange(file.absolutePath)
                } catch (_: Exception) {}
            }
        }

        AlertDialog(
            onDismissRequest = catalogoVm::cancelarEdicionProducto,
            title = { Text("Editar Producto: ${prod.nombre}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.errorOperacion?.let { Text(it, color = Color(0xFFD32F2F)) }
                    OutlinedTextField(
                        value = uiState.editStockInput,
                        onValueChange = catalogoVm::onEditStockChange,
                        label = { Text("Existencias reales en estante") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = uiState.editPrecioInput,
                        onValueChange = catalogoVm::onEditPrecioChange,
                        label = { Text("Precio unitario ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedButton(
                        onClick = { editGalleryLauncher.launch("image/*") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cambiar foto de galería")
                    }
                    ImagenProducto(
                        imagenUri = uiState.editImagenUri,
                        contentDescription = prod.nombre,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !uiState.operando,
                    onClick = { catalogoVm.confirmarAjusteProducto(prod) },
                    colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl)
                ) { Text("Confirmar Ajuste") }
            },
            dismissButton = {
                TextButton(onClick = catalogoVm::cancelarEdicionProducto) { Text("Cerrar") }
            }
        )
    }
}

// ── Tarjeta de producto ───────────────────────────────────────────────────────

@Composable
private fun ProductoGridCard(
    prod: ProductoEntity,
    esAdmin: Boolean,
    onCardClick: () -> Unit,
    onAddCart: () -> Unit,
    onEditAdmin: () -> Unit,
    onDeleteAdmin: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                ImagenProducto(
                    imagenUri = prod.imagenUri,
                    contentDescription = prod.nombre,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = Color.White.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        prod.formato,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = VerdeOyl,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = prod.nombre,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = prod.categoria, fontSize = 11.sp, color = Color.Gray)

            Spacer(modifier = Modifier.height(6.dp))

            // Fila 1: Precio y Stock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$${prod.precio}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = VerdeOyl
                )
                val stockBajo = prod.stock <= 5
                Text(
                    text = "${prod.stock} un.",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (stockBajo) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Fila 2: Botones de Admin o Cliente
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (esAdmin) {
                    FilledTonalButton(
                        onClick = onEditAdmin,
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Editar", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }

                    FilledTonalIconButton(
                        onClick = onDeleteAdmin,
                        modifier = Modifier.size(34.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar",
                            modifier = Modifier.size(17.dp)
                        )
                    }
                } else {
                    Button(
                        onClick = onAddCart,
                        enabled = prod.stock > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddShoppingCart,
                            contentDescription = "Agregar",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Agregar",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
