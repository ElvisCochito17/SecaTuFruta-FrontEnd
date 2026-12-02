package cl.duoc.secatufruta

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cl.duoc.secatufruta.di.AppContainer
import cl.duoc.secatufruta.ui.screens.AuthScreen
import cl.duoc.secatufruta.ui.screens.BienvenidaScreen
import cl.duoc.secatufruta.ui.screens.MainScaffold
import cl.duoc.secatufruta.viewmodel.AuthViewModel
import cl.duoc.secatufruta.viewmodel.CarritoViewModel
import cl.duoc.secatufruta.viewmodel.CatalogoViewModel
import cl.duoc.secatufruta.viewmodel.MapaViewModel
import cl.duoc.secatufruta.viewmodel.PedidosViewModel
import cl.duoc.secatufruta.viewmodel.PerfilViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface {
                    val navController = rememberNavController()
                    val context = LocalContext.current.applicationContext
                    val appContainer = AppContainer(context)
                    val factory = appContainer.viewModelFactory

                    // ── ViewModels usando AppContainer.viewModelFactory ──────────────────
                    val authVm: AuthViewModel = viewModel(factory = factory)
                    val catalogoVm: CatalogoViewModel = viewModel(factory = factory)
                    val carritoVm: CarritoViewModel = viewModel(factory = factory)
                    val pedidosVm: PedidosViewModel = viewModel(factory = factory)
                    val perfilVm: PerfilViewModel = viewModel(factory = factory)
                    val mapaVm: MapaViewModel = viewModel(factory = factory)

                    // Seed de datos: se dispara una sola vez con la lista de productos real
                    val productos by catalogoVm.productos.collectAsState()
                    authVm.precargarUsuariosDemo(productos)

                    // ── Navegación ──────────────────────────────────────────────────────
                    NavHost(navController = navController, startDestination = "bienvenida") {

                        composable("bienvenida") {
                            BienvenidaScreen(onComenzar = {
                                navController.navigate("auth") {
                                    popUpTo("bienvenida") { inclusive = true }
                                    launchSingleTop = true
                                }
                            })
                        }

                        composable("auth") {
                            AuthScreen(
                                vm = authVm,
                                onLoginSuccess = {
                                    navController.navigate("main") {
                                        popUpTo(0) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable("main") {
                            val authState by authVm.uiState.collectAsState()
                            val usuario = authState.usuarioActual

                            LaunchedEffect(usuario) {
                                if (usuario == null) {
                                    navController.navigate("auth") {
                                        popUpTo(0) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            }

                            if (usuario != null) {
                                MainScaffold(
                                    authVm = authVm,
                                    catalogoVm = catalogoVm,
                                    carritoVm = carritoVm,
                                    pedidosVm = pedidosVm,
                                    perfilVm = perfilVm,
                                    mapaVm = mapaVm,
                                    usuario = usuario,
                                    onLogout = {
                                        authVm.cerrarSesion()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
