package cl.duoc.secatufruta.ui.screens

import android.Manifest
import android.os.Build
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.secatufruta.ui.theme.FondoCrema
import cl.duoc.secatufruta.ui.theme.VerdeOyl
import cl.duoc.secatufruta.ui.theme.VerdePastel
import cl.duoc.secatufruta.utils.ChilePhoneVisualTransformation
import cl.duoc.secatufruta.viewmodel.AuthViewModel

@Composable
fun AuthScreen(vm: AuthViewModel, onLoginSuccess: () -> Unit) {
    val uiState by vm.uiState.collectAsState()
    var esRegistro by remember { mutableStateOf(false) }
    var rolSeleccionadoTab by remember { mutableStateOf("Cliente") }
    var mostrarPass by remember { mutableStateOf(false) }
    var avatarElegido by remember { mutableIntStateOf(1) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoCrema)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            modifier = Modifier.size(72.dp),
            shape = CircleShape,
            color = VerdePastel
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(if (esRegistro) "👩🏻‍🌾" else "🌿", fontSize = 34.sp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (esRegistro) "Crear Cuenta" else "OYL FRUTOS SECOS",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = VerdeOyl
        )
        Text(
            text = if (esRegistro) "Regístrate para hacer tus pedidos ágiles" else "Bienvenido de vuelta",
            fontSize = 14.sp,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(18.dp))

        if (!esRegistro) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFFEAEAEA),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Row(modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)) {
                    listOf("Cliente", "Administrador").forEach { rol ->
                        val activo = rolSeleccionadoTab == rol
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(if (activo) VerdeOyl else Color.Transparent)
                                .clickable {
                                    rolSeleccionadoTab = rol
                                    vm.seleccionarRolDemo(rol)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = rol,
                                color = if (activo) Color.White else Color.DarkGray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                if (esRegistro) {
                    OutlinedTextField(
                        value = uiState.nombreInput,
                        onValueChange = vm::onNombreChange,
                        label = { Text("Nombre completo") },
                        leadingIcon = { Icon(Icons.Default.Person, null, tint = VerdeOyl) },
                        isError = uiState.errorNombre != null,
                        supportingText = { uiState.errorNombre?.let { Text(it) } },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = uiState.correoInput,
                    onValueChange = vm::onCorreoChange,
                    label = { Text("Correo electrónico") },
                    leadingIcon = { Icon(Icons.Default.Email, null, tint = VerdeOyl) },
                    isError = uiState.errorCorreo != null,
                    supportingText = { uiState.errorCorreo?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.passInput,
                    onValueChange = vm::onPassChange,
                    label = { Text("Contraseña") },
                    leadingIcon = { Icon(Icons.Default.Lock, null, tint = VerdeOyl) },
                    trailingIcon = {
                        IconButton(onClick = { mostrarPass = !mostrarPass }) {
                            Icon(
                                if (mostrarPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    visualTransformation = if (mostrarPass) VisualTransformation.None else PasswordVisualTransformation(),
                    isError = uiState.errorPass != null,
                    supportingText = { uiState.errorPass?.let { Text(it) } },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (esRegistro) {
                    OutlinedTextField(
                        value = uiState.telefonoInput,
                        onValueChange = vm::onTelefonoChange,
                        label = { Text("Teléfono") },
                        leadingIcon = { Icon(Icons.Default.PhoneAndroid, null, tint = VerdeOyl) },
                        isError = uiState.errorTelefono != null,
                        supportingText = { uiState.errorTelefono?.let { Text(it) } },
                        visualTransformation = ChilePhoneVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.direccionInput,
                        onValueChange = vm::onDireccionChange,
                        label = { Text("Dirección") },
                        leadingIcon = { Icon(Icons.Default.LocationOn, null, tint = VerdeOyl) },
                        isError = uiState.errorDireccion != null,
                        supportingText = { uiState.errorDireccion?.let { Text(it) } },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Selecciona un avatar", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val avatares = listOf("👩🏻", "🧑🏽", "👩🏼‍🦱")
                        avatares.forEachIndexed { index, emoji ->
                            val seleccionado = avatarElegido == index
                            Box(contentAlignment = Alignment.BottomEnd) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (seleccionado) VerdePastel else Color(0xFFF2F2F2),
                                    modifier = Modifier
                                        .size(64.dp)
                                        .border(
                                            width = if (seleccionado) 2.dp else 0.dp,
                                            color = if (seleccionado) VerdeOyl else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { avatarElegido = index }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(emoji, fontSize = 30.sp)
                                    }
                                }
                                if (seleccionado) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = VerdeOyl,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .background(Color.White, CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }

                uiState.mensajeGlobal?.let { mensaje ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = Color(0xFFFFEBEE),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            mensaje,
                            color = Color(0xFFC62828),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                val tieneErroresRegistro = uiState.errorNombre != null || uiState.errorCorreo != null ||
                        uiState.errorPass != null || uiState.errorTelefono != null || uiState.errorDireccion != null

                Button(
                    onClick = {
                        if (esRegistro) vm.validarYRegistrar { onLoginSuccess() }
                        else vm.validarYLogin { onLoginSuccess() }
                    },
                    enabled = !uiState.cargando && (!esRegistro || !tieneErroresRegistro),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VerdeOyl)
                ) {
                    if (uiState.cargando) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                    } else {
                        Text(
                            if (esRegistro) "Crear Cuenta" else "Iniciar Sesión",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        TextButton(onClick = {
            esRegistro = !esRegistro
            vm.limpiarMensajeGlobal()
        }) {
            Text(
                if (esRegistro) "¿Ya tienes cuenta? Inicia sesión" else "¿No tienes cuenta? Regístrate",
                color = VerdeOyl,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
