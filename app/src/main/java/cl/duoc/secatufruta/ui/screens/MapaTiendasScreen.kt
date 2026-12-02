package cl.duoc.secatufruta.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cl.duoc.secatufruta.data.model.PuntoSucursal
import cl.duoc.secatufruta.ui.theme.VerdeOyl
import cl.duoc.secatufruta.ui.theme.VerdePastel
import cl.duoc.secatufruta.viewmodel.MapaEvento
import cl.duoc.secatufruta.viewmodel.MapaViewModel
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

@Composable
fun MapaTiendasScreen(mapaVm: MapaViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by mapaVm.uiState.collectAsState()

    val categorias = listOf("Todas", "Tiendas", "Puntos de retiro")

    // Manejo de eventos One-Shot (Navegación / Rutas externas)
    LaunchedEffect(Unit) {
        mapaVm.eventos.collect { evento ->
            when (evento) {
                is MapaEvento.AbrirRutaNavegacion -> {
                    try {
                        val uri = Uri.parse("geo:${evento.latitud},${evento.longitud}?q=${evento.latitud},${evento.longitud}(${Uri.encode(evento.nombre)})")
                        val intent = Intent(Intent.ACTION_VIEW, uri)
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        try {
                            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${evento.latitud},${evento.longitud}")
                            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
                        } catch (_: Exception) {
                            Toast.makeText(context, "No se pudo abrir una aplicación de mapas.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                is MapaEvento.MostrarMensaje -> {
                    Toast.makeText(context, evento.mensaje, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        Configuration.getInstance().load(context, context.getSharedPreferences("osmdroid", 0))
        Configuration.getInstance().userAgentValue = context.packageName
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            isTilesScaledToDpi = true
            controller.setZoom(13.5)
            uiState.sucursales.firstOrNull()?.let { primera ->
                controller.setCenter(GeoPoint(primera.latitud, primera.longitud))
            }
        }
    }

    val locationOverlay = remember {
        MyLocationNewOverlay(GpsMyLocationProvider(context), mapView).apply {
            enableMyLocation()
        }
    }

    // Actualizar marcadores dinámicamente según filtros y búsqueda
    remember(mapView, uiState.sucursalesFiltradas) {
        mapView.overlays.clear()
        uiState.sucursalesFiltradas.forEach { suc ->
            val marker = Marker(mapView).apply {
                position = GeoPoint(suc.latitud, suc.longitud)
                title = suc.nombre
                snippet = "${suc.tipo} • ${suc.direccion}"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { clickedMarker, _ ->
                    mapaVm.seleccionarSucursal(suc)
                    mapView.controller.animateTo(clickedMarker.position)
                    true
                }
            }
            mapView.overlays.add(marker)
        }
        mapView.overlays.add(locationOverlay)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    locationOverlay.enableMyLocation()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    mapView.onPause()
                    locationOverlay.disableMyLocation()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.any { it }) {
            locationOverlay.enableMyLocation()
            locationOverlay.myLocation?.let { punto ->
                mapView.controller.animateTo(punto)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // ── Mapa de fondo ────────────────────────────────────────────────────
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())

        // ── Buscador y Filtros superiores ───────────────────────────────────
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            OutlinedTextField(
                value = uiState.busqueda,
                onValueChange = mapaVm::onBusquedaChange,
                placeholder = { Text("Buscar sucursal o dirección...") },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = VerdeOyl) },
                trailingIcon = {
                    if (uiState.busqueda.isNotBlank()) {
                        IconButton(onClick = { mapaVm.onBusquedaChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpiar", tint = Color.Gray)
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categorias) { cat ->
                    val activo = uiState.categoriaFiltro == cat
                    FilterChip(
                        selected = activo,
                        onClick = { mapaVm.onCategoriaChange(cat) },
                        label = {
                            Text(
                                cat,
                                fontWeight = if (activo) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VerdeOyl,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White
                        ),
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }

        // ── Panel Inferior (Sucursal Seleccionada) ───────────────────────────
        uiState.sucursalSeleccionada?.let { suc ->
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 84.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = VerdePastel,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (suc.tipo.equals("Tienda", ignoreCase = true)) Icons.Default.Storefront else Icons.Default.Inventory2,
                                    contentDescription = null,
                                    tint = VerdeOyl
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(suc.nombre, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = VerdeOyl)
                            }
                            Text("${suc.tipo} • ${suc.direccion}", fontSize = 12.sp, color = Color.DarkGray)
                            Text(suc.horario, fontSize = 11.sp, color = Color.Gray)
                        }
                        IconButton(onClick = { mapaVm.seleccionarSucursal(null) }) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color.Gray)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { mapaVm.abrirDetallesSucursal(suc) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = VerdeOyl)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ver detalles", fontSize = 12.sp, color = VerdeOyl, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = {
                                mapaVm.solicitarComoLlegar(suc)
                                mapView.controller.animateTo(GeoPoint(suc.latitud, suc.longitud))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cómo llegar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // ── Atribución OpenStreetMap ─────────────────────────────────────────
        Text(
            text = "© OpenStreetMap contributors",
            style = MaterialTheme.typography.labelSmall,
            color = Color.DarkGray,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
                .background(Color.White.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )

        // ── Botón flotante Mi Ubicación ───────────────────────────────────────
        FloatingActionButton(
            onClick = {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
                locationOverlay.myLocation?.let { punto ->
                    mapView.controller.animateTo(punto)
                }
            },
            containerColor = VerdeOyl,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(Icons.Default.MyLocation, contentDescription = "Mi ubicación")
        }
    }

    // ── Modal de Detalles de la Sucursal ─────────────────────────────────────
    if (uiState.mostrarModalDetalles) {
        uiState.sucursalSeleccionada?.let { sucursal ->
            ModalDetalleSucursal(
                sucursal = sucursal,
                onDismiss = mapaVm::cerrarDetallesModal,
                onComoLlegar = {
                    mapaVm.solicitarComoLlegar(sucursal)
                    mapaVm.cerrarDetallesModal()
                }
            )
        }
    }
}

@Composable
private fun ModalDetalleSucursal(
    sucursal: PuntoSucursal,
    onDismiss: () -> Unit,
    onComoLlegar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = VerdePastel,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (sucursal.tipo.equals("Tienda", ignoreCase = true)) Icons.Default.Storefront else Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = VerdeOyl,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(sucursal.nombre, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = VerdeOyl)
                    Surface(
                        color = VerdePastel,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            sucursal.tipo,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = VerdeOyl,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalDivider()

                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = VerdeOyl, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Dirección", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray)
                        Text(sucursal.direccion, fontSize = 14.sp)
                    }
                }

                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.AccessTime, contentDescription = null, tint = VerdeOyl, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Horario de atención", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray)
                        Text(sucursal.horario, fontSize = 14.sp)
                    }
                }

                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = VerdeOyl, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Indicaciones para el retiro", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Gray)
                        Text(sucursal.indicaciones, fontSize = 13.sp, color = Color.DarkGray)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onComoLlegar,
                colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cómo llegar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = Color.Gray)
            }
        }
    )
}
