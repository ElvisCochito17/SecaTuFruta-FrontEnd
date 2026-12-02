package cl.duoc.secatufruta.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import cl.duoc.secatufruta.data.model.UsuarioEntity
import cl.duoc.secatufruta.ui.theme.FondoCrema
import cl.duoc.secatufruta.ui.theme.VerdeOyl
import cl.duoc.secatufruta.ui.theme.VerdePastel
import cl.duoc.secatufruta.utils.ChilePhoneVisualTransformation
import cl.duoc.secatufruta.viewmodel.AuthViewModel
import cl.duoc.secatufruta.viewmodel.PerfilEvento
import cl.duoc.secatufruta.viewmodel.PerfilViewModel

@Composable
fun PerfilScreen(
    authVm: AuthViewModel,
    perfilVm: PerfilViewModel,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val authState by authVm.uiState.collectAsState()
    val perfilState by perfilVm.uiState.collectAsState()

    val user: UsuarioEntity = authState.usuarioActual ?: return
    val esAdmin = user.rol.equals("ADMIN", ignoreCase = true) ||
            user.rol.equals("ADMINISTRADOR", ignoreCase = true)

    // Auditoría periódica de permisos
    fun auditarPermisos() {
        val camaraOk = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val ubicacionOk = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        perfilVm.actualizarEstadoPermisos(camara = camaraOk, ubicacion = ubicacionOk)
    }

    LaunchedEffect(Unit) {
        auditarPermisos()
        perfilVm.eventos.collect { evento ->
            when (evento) {
                is PerfilEvento.MostrarMensaje -> {
                    Toast.makeText(context, evento.mensaje, Toast.LENGTH_SHORT).show()
                }
                is PerfilEvento.PerfilActualizado -> {
                    authVm.actualizarUsuario(evento.usuario)
                }
                is PerfilEvento.CerrarSesionSolicitado -> {
                    authVm.cerrarSesion()
                    onLogout()
                }
            }
        }
    }

    val launcherPermisoNotificaciones = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            Toast.makeText(context, "Permiso de notificaciones activado.", Toast.LENGTH_SHORT).show()
        }
    }

    val launcherPermisoCamara = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        auditarPermisos()
    }

    val launcherPermisoUbicacion = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        auditarPermisos()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoCrema)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ── Avatar con opción de cambio ──────────────────────────────────────
        Box(contentAlignment = Alignment.BottomEnd) {
            Surface(
                shape = CircleShape,
                color = VerdePastel,
                modifier = Modifier
                    .size(92.dp)
                    .clickable { perfilVm.abrirModalAvatar() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(perfilState.avatarSeleccionado, fontSize = 48.sp)
                }
            }
            Surface(
                shape = CircleShape,
                color = VerdeOyl,
                modifier = Modifier
                    .size(28.dp)
                    .clickable { perfilVm.abrirModalAvatar() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Cambiar avatar",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(user.nombre, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Text(user.correo, fontSize = 14.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(6.dp))
        Surface(color = VerdePastel, shape = RoundedCornerShape(50)) {
            Text(
                if (esAdmin) "Perfil: Administrador OYL" else "Perfil: Cliente OYL",
                color = VerdeOyl,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── Datos Personales (Vista o Edición) ────────────────────────────────
        if (!perfilState.modoEdicion) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FilaPerfilItem(Icons.Default.Person, "Nombre completo", user.nombre)
                    HorizontalDivider()
                    FilaPerfilItem(Icons.Default.Phone, "Teléfono de contacto", user.telefono)
                    HorizontalDivider()
                    FilaPerfilItem(Icons.Default.LocationOn, "Dirección registrada", user.direccion)
                    HorizontalDivider()
                    FilaPerfilItem(Icons.Default.Email, "Correo electrónico", user.correo)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = { perfilVm.iniciarEdicion(user) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Edit, null, tint = VerdeOyl)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Editar Datos Personales", color = VerdeOyl, fontWeight = FontWeight.Bold)
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Editar información", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = VerdeOyl)

                    OutlinedTextField(
                        value = perfilState.editNombreInput,
                        onValueChange = perfilVm::onEditNombreChange,
                        label = { Text("Nombre completo") },
                        isError = perfilState.errorNombre != null,
                        supportingText = { perfilState.errorNombre?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = perfilState.editTelefonoInput,
                        onValueChange = perfilVm::onEditTelefonoChange,
                        label = { Text("Teléfono") },
                        isError = perfilState.errorTelefono != null,
                        supportingText = { perfilState.errorTelefono?.let { Text(it) } },
                        visualTransformation = ChilePhoneVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = perfilState.editDireccionInput,
                        onValueChange = perfilVm::onEditDireccionChange,
                        label = { Text("Dirección") },
                        isError = perfilState.errorDireccion != null,
                        supportingText = { perfilState.errorDireccion?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = perfilVm::cancelarEdicion,
                            modifier = Modifier.weight(1f)
                        ) { Text("Cancelar") }

                        val tieneErroresPerfil = perfilState.errorNombre != null ||
                                perfilState.errorTelefono != null ||
                                perfilState.errorDireccion != null

                        Button(
                            onClick = {
                                perfilVm.guardarCambios(user) { actualizado ->
                                    authVm.actualizarUsuario(actualizado)
                                }
                            },
                            enabled = !tieneErroresPerfil,
                            colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl),
                            modifier = Modifier.weight(1f)
                        ) { Text("Guardar") }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── Opciones específicas según ROL ───────────────────────────────────
        Text(
            if (esAdmin) "PANEL DE ADMINISTRACIÓN" else "MI CUENTA",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Gray,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                if (esAdmin) {
                    FilaOpcionMenu(
                        icono = Icons.Default.Tune,
                        titulo = "Preferencias operativas",
                        subtitulo = "Alertas de stock bajo y avisos de nuevos pedidos",
                        onClick = perfilVm::abrirModalPreferenciasAdmin
                    )
                } else {
                    FilaOpcionMenu(
                        icono = Icons.Default.Place,
                        titulo = "Mis direcciones",
                        subtitulo = "Dirección de despacho y puntos de retiro",
                        onClick = perfilVm::abrirModalDirecciones
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp))
                    FilaOpcionMenu(
                        icono = Icons.Default.Payment,
                        titulo = "Métodos de pago",
                        subtitulo = "Webpay, tarjetas y transferencia",
                        onClick = perfilVm::abrirModalMetodosPago
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── Ajustes Generales: Notificaciones, Permisos y Soporte ────────────
        Text(
            "AJUSTES GENERALES",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Gray,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                FilaOpcionMenu(
                    icono = Icons.Default.Notifications,
                    titulo = "Notificaciones",
                    subtitulo = "Avisos de pedidos y promociones OYL",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            launcherPermisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        perfilVm.abrirModalNotificaciones()
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp))
                FilaOpcionMenu(
                    icono = Icons.Default.Security,
                    titulo = "Permisos de la aplicación",
                    subtitulo = "Cámara para QR y Ubicación para tiendas",
                    onClick = {
                        auditarPermisos()
                        perfilVm.abrirModalPermisos()
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp))
                FilaOpcionMenu(
                    icono = Icons.Default.HelpOutline,
                    titulo = "Ayuda y soporte",
                    subtitulo = "Preguntas frecuentes, contacto y locales",
                    onClick = perfilVm::abrirModalAyuda
                )
            }
        }



        Spacer(modifier = Modifier.height(24.dp))

        // ── Cerrar Sesión ────────────────────────────────────────────────────
        Button(
            onClick = {
                perfilVm.solicitarCerrarSesion()
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(Icons.Default.ExitToApp, null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Cerrar sesión", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }

    // ── MODALES INTERACTIVOS ─────────────────────────────────────────────────

    // Modal Selección Avatar
    if (perfilState.mostrarModalAvatar) {
        AlertDialog(
            onDismissRequest = perfilVm::cerrarModalAvatar,
            title = { Text("Selecciona tu Avatar", fontWeight = FontWeight.Bold) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    perfilVm.avataresDisponibles.forEach { avatar ->
                        val seleccionado = perfilState.avatarSeleccionado == avatar
                        Surface(
                            shape = CircleShape,
                            color = if (seleccionado) VerdePastel else Color(0xFFF2F2F2),
                            modifier = Modifier
                                .size(50.dp)
                                .border(
                                    width = if (seleccionado) 2.dp else 0.dp,
                                    color = if (seleccionado) VerdeOyl else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { perfilVm.seleccionarAvatar(avatar) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(avatar, fontSize = 24.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = perfilVm::cerrarModalAvatar) { Text("Aceptar", color = VerdeOyl) }
            }
        )
    }

    // Modal Mis Direcciones (Cliente)
    if (perfilState.mostrarModalDirecciones) {
        var nuevaDireccion by remember { mutableStateOf(perfilState.direccionDespacho) }
        AlertDialog(
            onDismissRequest = perfilVm::cerrarModalDirecciones,
            title = { Text("Mis Direcciones", fontWeight = FontWeight.Bold, color = VerdeOyl) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Dirección para despacho a domicilio:", fontSize = 12.sp, color = Color.Gray)
                    OutlinedTextField(
                        value = nuevaDireccion,
                        onValueChange = { nuevaDireccion = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider()
                    Text("Punto de retiro habitual:", fontSize = 12.sp, color = Color.Gray)
                    Text(perfilState.direccionRetiro, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        perfilVm.actualizarDireccionDespacho(nuevaDireccion)
                        perfilVm.cerrarModalDirecciones()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl)
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = perfilVm::cerrarModalDirecciones) { Text("Cerrar") }
            }
        )
    }

    // Modal Métodos de Pago (Cliente)
    if (perfilState.mostrarModalMetodosPago) {
        AlertDialog(
            onDismissRequest = perfilVm::cerrarModalMetodosPago,
            title = { Text("Métodos de Pago", fontWeight = FontWeight.Bold, color = VerdeOyl) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    perfilVm.metodosPagoDisponibles.forEach { metodo ->
                        val activo = perfilState.metodoPagoSeleccionado == metodo
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { perfilVm.seleccionarMetodoPago(metodo) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (activo) VerdePastel else Color(0xFFF9F9F9)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = activo,
                                    onClick = { perfilVm.seleccionarMetodoPago(metodo) },
                                    colors = RadioButtonDefaults.colors(selectedColor = VerdeOyl)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(metodo, fontSize = 13.sp, fontWeight = if (activo) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = perfilVm::cerrarModalMetodosPago) { Text("Listo", color = VerdeOyl) }
            }
        )
    }

    // Modal Preferencias Operativas (Admin)
    if (perfilState.mostrarModalPreferenciasAdmin) {
        AlertDialog(
            onDismissRequest = perfilVm::cerrarModalPreferenciasAdmin,
            title = { Text("Preferencias Operativas", fontWeight = FontWeight.Bold, color = VerdeOyl) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Alerta de stock bajo", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Avisar cuando queden menos de ${perfilState.alertaStockMinimo} un.", fontSize = 12.sp, color = Color.Gray)
                        }
                        Slider(
                            value = perfilState.alertaStockMinimo.toFloat(),
                            onValueChange = { perfilVm.onAlertaStockChange(it.toInt()) },
                            valueRange = 5f..30f,
                            steps = 4,
                            modifier = Modifier.width(110.dp)
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Avisar nuevos pedidos", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Notificación inmediata al confirmarse compras", fontSize = 12.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = perfilState.notificarNuevosPedidos,
                            onCheckedChange = perfilVm::toggleNotificarNuevosPedidos,
                            colors = SwitchDefaults.colors(checkedTrackColor = VerdeOyl)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = perfilVm::cerrarModalPreferenciasAdmin,
                    colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl)
                ) { Text("Guardar Ajustes") }
            }
        )
    }

    // Modal Configuración Notificaciones
    if (perfilState.mostrarModalNotificaciones) {
        AlertDialog(
            onDismissRequest = perfilVm::cerrarModalNotificaciones,
            title = { Text("Configurar Notificaciones", fontWeight = FontWeight.Bold, color = VerdeOyl) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Estado de mis pedidos", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Avisar cambios de validación a entrega", fontSize = 12.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = perfilState.notifPedidosActivas,
                            onCheckedChange = perfilVm::toggleNotifPedidos,
                            colors = SwitchDefaults.colors(checkedTrackColor = VerdeOyl)
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ofertas y promociones", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Descuentos semanales de frutos secos", fontSize = 12.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = perfilState.notifPromocionesActivas,
                            onCheckedChange = perfilVm::toggleNotifPromociones,
                            colors = SwitchDefaults.colors(checkedTrackColor = VerdeOyl)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = perfilVm::cerrarModalNotificaciones) { Text("Aceptar", color = VerdeOyl) }
            }
        )
    }

    // Modal Permisos del Dispositivo
    if (perfilState.mostrarModalPermisos) {
        AlertDialog(
            onDismissRequest = perfilVm::cerrarModalPermisos,
            title = { Text("Permisos de la Aplicación", fontWeight = FontWeight.Bold, color = VerdeOyl) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cámara (Lector QR)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                if (perfilState.permisoCamaraConcedido) "✓ Concedido" else "✗ Pendiente",
                                fontSize = 12.sp,
                                color = if (perfilState.permisoCamaraConcedido) VerdeOyl else Color(0xFFD32F2F)
                            )
                        }
                        if (!perfilState.permisoCamaraConcedido) {
                            Button(
                                onClick = { launcherPermisoCamara.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl),
                                shape = RoundedCornerShape(8.dp)
                            ) { Text("Solicitar", fontSize = 11.sp) }
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ubicación (Mapa)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                if (perfilState.permisoUbicacionConcedido) "✓ Concedido" else "✗ Pendiente",
                                fontSize = 12.sp,
                                color = if (perfilState.permisoUbicacionConcedido) VerdeOyl else Color(0xFFD32F2F)
                            )
                        }
                        if (!perfilState.permisoUbicacionConcedido) {
                            Button(
                                onClick = {
                                    launcherPermisoUbicacion.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl),
                                shape = RoundedCornerShape(8.dp)
                            ) { Text("Solicitar", fontSize = 11.sp) }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Abrir Ajustes del Teléfono", fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = perfilVm::cerrarModalPermisos) { Text("Cerrar", color = VerdeOyl) }
            }
        )
    }

    // Modal Ayuda y Soporte
    if (perfilState.mostrarModalAyuda) {
        AlertDialog(
            onDismissRequest = perfilVm::cerrarModalAyuda,
            title = { Text("Ayuda y Soporte OYL", fontWeight = FontWeight.Bold, color = VerdeOyl) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("• Casa Matriz: Alonso de Ovalle 1586, Santiago", fontSize = 13.sp)
                    Text("• WhatsApp de atención: +56 9 1234 5678", fontSize = 13.sp)
                    Text("• Correo: contacto@secatufruta.cl", fontSize = 13.sp)
                    Text("• Horario: Lunes a Sábado de 09:00 a 20:00 hrs", fontSize = 13.sp)
                    HorizontalDivider()
                    Text("Pedidos garantizados en empaques biodegradables de 250gr a granel.", fontSize = 12.sp, color = Color.Gray)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        try {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+56912345678"))
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            Toast.makeText(context, "No hay app de teléfono disponible.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Llamar")
                }
            },
            dismissButton = {
                TextButton(onClick = perfilVm::cerrarModalAyuda) { Text("Cerrar") }
            }
        )
    }

    // Modal Confirmación Cerrar Sesión
    if (perfilState.mostrarModalConfirmarCerrarSesion) {
        AlertDialog(
            onDismissRequest = perfilVm::cerrarModalConfirmarCerrarSesion,
            title = { Text("Cerrar Sesión", fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F)) },
            text = { Text("¿Estás seguro de que deseas cerrar tu sesión?") },
            confirmButton = {
                Button(
                    onClick = perfilVm::confirmarCerrarSesion,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text("Sí, cerrar sesión")
                }
            },
            dismissButton = {
                TextButton(onClick = perfilVm::cerrarModalConfirmarCerrarSesion) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun FilaPerfilItem(
    icono: ImageVector,
    titulo: String,
    valor: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = VerdePastel, modifier = Modifier.size(38.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icono, null, tint = VerdeOyl, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(titulo, fontSize = 12.sp, color = Color.Gray)
            Text(valor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun FilaOpcionMenu(
    icono: ImageVector,
    titulo: String,
    subtitulo: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = VerdePastel,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icono, contentDescription = null, tint = VerdeOyl, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(subtitulo, fontSize = 12.sp, color = Color.Gray)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.LightGray)
    }
}
