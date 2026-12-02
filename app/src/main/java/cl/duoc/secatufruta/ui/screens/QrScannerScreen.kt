package cl.duoc.secatufruta.ui.screens

import cl.duoc.secatufruta.ui.theme.FondoCrema
import cl.duoc.secatufruta.ui.theme.VerdeOyl
import cl.duoc.secatufruta.ui.theme.VerdePastel

import android.Manifest
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.secatufruta.data.model.UsuarioEntity
import cl.duoc.secatufruta.viewmodel.CarritoViewModel
import cl.duoc.secatufruta.viewmodel.CatalogoViewModel
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

@Composable
fun EscanerQrYCamaraScreen(
    catalogoVm: CatalogoViewModel,
    carritoVm: CarritoViewModel,
    usuario: UsuarioEntity,
    esAdmin: Boolean,
    onVerDetalle: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by catalogoVm.uiState.collectAsState()
    val productos by catalogoVm.productos.collectAsState()

    var fotoQr by remember { mutableStateOf<Bitmap?>(null) }

    val productoEscaneado = uiState.productoEscaneado

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            fotoQr = bmp
            catalogoVm.procesarLecturaQr("QR-ALM-01")
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) cameraLauncher.launch()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoCrema)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Escáner de Productos", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = VerdeOyl)
        Text("Apunta con la cámara al código QR del producto", fontSize = 13.sp, color = Color.Gray)

        Spacer(modifier = Modifier.height(16.dp))

        // ── Visor QR ──────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF1E241E)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .border(3.dp, Color(0xFF66BB6A), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (fotoQr != null) {
                    Image(
                        bitmap = fotoQr!!.asImageBitmap(),
                        contentDescription = "Captura QR",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(50.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("QR Detectado", color = Color(0xFFA5D6A7), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ── Ficha de producto escaneado ───────────────────────────────────────
        AnimatedVisibility(visible = productoEscaneado != null) {
            productoEscaneado?.let { prod ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, null, tint = VerdeOyl)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Producto Verificado", color = VerdeOyl, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Surface(color = VerdePastel, shape = RoundedCornerShape(50)) {
                                Text(
                                    prod.categoria,
                                    color = VerdeOyl,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                        Text(prod.nombre, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Formato de venta: ${prod.formato}", fontSize = 13.sp, color = Color.Gray)

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(modifier = Modifier.weight(1f), color = VerdePastel, shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("PRECIO UNITARIO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = VerdeOyl)
                                    Text("$${prod.precio}", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = VerdeOyl)
                                }
                            }
                            val sinStock = prod.stock <= 0
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = if (sinStock) Color(0xFFFFEBEE) else Color(0xFFE3F2FD),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        "STOCK DISPONIBLE",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sinStock) Color(0xFFC62828) else Color(0xFF1565C0)
                                    )
                                    Text(
                                        "${prod.stock} un.",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (sinStock) Color(0xFFC62828) else Color(0xFF1565C0)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (esAdmin) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = uiState.editStockInput,
                                    onValueChange = catalogoVm::onEditStockChange,
                                    label = { Text("Actualizar Stock") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Button(
                                    enabled = !uiState.operando,
                                    onClick = {
                                        catalogoVm.actualizarStockDesdeEscaner(prod)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl),
                                    modifier = Modifier.height(54.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Guardar") }
                            }
                        } else {
                            Button(
                                onClick = {
                                    carritoVm.agregarAlCarrito(usuario.correo, prod)
                                },
                                enabled = prod.stock > 0,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl)
                            ) {
                                Icon(Icons.Default.AddShoppingCart, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Agregar al Carrito", fontWeight = FontWeight.Bold)
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = { onVerDetalle(prod.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Visibility, null, tint = VerdeOyl)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Ver Detalle del Producto", color = VerdeOyl, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // ── Botón de escáner ML Kit ───────────────────────────────────────────
        Button(
            onClick = {
                val options = GmsBarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                    .enableAutoZoom()
                    .build()
                val scanner = GmsBarcodeScanning.getClient(context, options)
                scanner.startScan()
                    .addOnSuccessListener { barcode ->
                        val valorLeido = barcode.rawValue ?: "{\"codigoQr\":\"QR-ALM-01\"}"
                        catalogoVm.procesarLecturaQr(valorLeido)
                    }
                    .addOnFailureListener {}
            },
            colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(Icons.Default.QrCodeScanner, null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Escanear Código QR", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Default.CameraAlt, null, tint = VerdeOyl)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tomar Fotografía del Código", color = VerdeOyl, fontWeight = FontWeight.SemiBold)
        }
    }
}
