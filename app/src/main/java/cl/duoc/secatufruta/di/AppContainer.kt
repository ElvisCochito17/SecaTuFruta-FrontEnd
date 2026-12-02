package cl.duoc.secatufruta.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.secatufruta.data.local.OylDao
import cl.duoc.secatufruta.data.local.OylDatabase
import cl.duoc.secatufruta.data.remote.ApiService
import cl.duoc.secatufruta.data.remote.RetrofitInstance
import cl.duoc.secatufruta.data.repository.AuthRepository
import cl.duoc.secatufruta.data.repository.CarritoRepository
import cl.duoc.secatufruta.data.repository.PedidoRepository
import cl.duoc.secatufruta.data.repository.ProductoRepository
import cl.duoc.secatufruta.viewmodel.*

class AppContainer(context: Context) {

    val database: OylDatabase = OylDatabase.getDatabase(context)
    val dao: OylDao = database.dao()
    val api: ApiService = RetrofitInstance.api

    val authRepository: AuthRepository by lazy { AuthRepository(dao, api) }
    val productoRepository: ProductoRepository by lazy { ProductoRepository(dao, api) }
    private val claveInstalacion: String by lazy {
        val prefs = context.applicationContext.getSharedPreferences("oyl_checkout", Context.MODE_PRIVATE)
        prefs.getString("instalacion", null) ?: java.util.UUID.randomUUID().toString().also {
            prefs.edit().putString("instalacion", it).commit()
        }
    }
    val carritoRepository: CarritoRepository by lazy { CarritoRepository(dao, api, claveInstalacion) }
    val pedidoRepository: PedidoRepository by lazy { PedidoRepository(dao, api) }

    val viewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer { AuthViewModel(authRepository) }
        initializer { CatalogoViewModel(productoRepository) }
        initializer { CarritoViewModel(carritoRepository) }
        initializer { PedidosViewModel(pedidoRepository) }
        initializer { PerfilViewModel(authRepository) }
        initializer { MapaViewModel() }
    }
}
