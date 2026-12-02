package cl.duoc.secatufruta.utils

import cl.duoc.secatufruta.data.model.ProductoEntity
import org.json.JSONObject

object QrParser {

    /**
     * Resuelve un producto a partir del contenido escaneado en un código QR.
     * Soporta formatos JSON {"codigoQr":"..."} o {"id":...}, o texto plano con código o nombre.
     */
    fun resolverProductoDesdeQr(textoLeido: String, lista: List<ProductoEntity>): ProductoEntity? {
        val limpio = textoLeido.trim()
        var codigoBuscado = limpio

        try {
            if (limpio.startsWith("{") && limpio.endsWith("}")) {
                val json = JSONObject(limpio)
                when {
                    json.has("codigoQr") -> codigoBuscado = json.getString("codigoQr")
                    json.has("id") -> {
                        val idJson = json.getInt("id")
                        return lista.find { it.id == idJson }
                    }
                }
            }
        } catch (_: Exception) {
            // Se asume texto plano si falla el parseo de JSON
        }

        return lista.find {
            it.codigoQr.equals(codigoBuscado, ignoreCase = true) ||
                it.nombre.contains(codigoBuscado, ignoreCase = true) ||
                codigoBuscado.contains(it.codigoQr, ignoreCase = true)
        } ?: lista.firstOrNull()
    }
}
