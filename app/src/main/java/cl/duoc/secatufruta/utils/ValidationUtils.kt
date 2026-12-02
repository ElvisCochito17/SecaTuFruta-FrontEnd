package cl.duoc.secatufruta.utils

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

class ChilePhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text.filter { it.isDigit() }
        val is56 = raw.startsWith("56")

        val sb = StringBuilder()
        sb.append("+56 ")

        val originalToTransformed = IntArray(raw.length + 1)

        for (i in raw.indices) {
            val transIdx = if (is56) {
                when {
                    i == 0 -> 1
                    i == 1 -> 2
                    i == 2 -> 4
                    i in 3..6 -> 6 + (i - 3)
                    else -> 11 + (i - 7)
                }
            } else {
                when {
                    i == 0 -> 4
                    i in 1..4 -> 6 + (i - 1)
                    else -> 11 + (i - 5)
                }
            }

            while (sb.length < transIdx) {
                sb.append(' ')
            }
            if (sb.length == transIdx) {
                sb.append(raw[i])
            } else {
                if (transIdx < sb.length) {
                    sb.setCharAt(transIdx, raw[i])
                } else {
                    sb.append(raw[i])
                }
            }

            originalToTransformed[i] = transIdx + 1
        }

        originalToTransformed[raw.length] = sb.length

        val transformedText = sb.toString()
        val transformedToOriginal = IntArray(transformedText.length + 1) { 0 }

        for (orig in raw.indices) {
            val trans = originalToTransformed[orig] - 1
            if (trans in transformedToOriginal.indices) {
                transformedToOriginal[trans] = orig
            }
        }

        for (t in transformedToOriginal.indices) {
            if (t == 0) {
                transformedToOriginal[t] = 0
            } else if (transformedToOriginal[t] == 0 && t > 0) {
                var o = 0
                for (origIdx in raw.indices) {
                    if ((originalToTransformed[origIdx] - 1) <= t) {
                        o = origIdx + 1
                    }
                }
                transformedToOriginal[t] = o
            }
        }
        transformedToOriginal[transformedText.length] = raw.length

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return if (offset <= 0) 0 else if (offset >= originalToTransformed.size) transformedText.length else originalToTransformed[offset.coerceIn(0, originalToTransformed.size - 1)]
            }
            override fun transformedToOriginal(offset: Int): Int {
                return if (offset <= 0) 0 else if (offset >= transformedToOriginal.size) raw.length else transformedToOriginal[offset.coerceIn(0, transformedToOriginal.size - 1)]
            }
        }

        return TransformedText(AnnotatedString(transformedText), offsetMapping)
    }
}

object ValidationUtils {

    fun filtrarTelefono(input: String): String {
        val digits = input.filter { it.isDigit() }
        return if (digits.startsWith("56")) {
            digits.take(11)
        } else if (digits.startsWith("9")) {
            digits.take(9)
        } else if (digits.startsWith("5")) {
            digits.take(11)
        } else {
            digits.take(9)
        }
    }

    fun validarTelefono(input: String): String? {
        val digitos = input.count { it.isDigit() }
        return when {
            digitos < 8 -> "El teléfono debe tener al menos 8 dígitos"
            else -> null
        }
    }

    fun formatearTelefonoChile(rawDigits: String): String {
        val digits = rawDigits.filter { it.isDigit() }
        val normalized = if (digits.startsWith("56")) {
            digits.take(11)
        } else if (digits.startsWith("9")) {
            "56" + digits.take(9)
        } else {
            if (digits.length >= 9) "56" + digits.take(9) else digits
        }

        return if (normalized.length >= 11) {
            val d2 = normalized[2]
            val b1 = normalized.substring(3, 7)
            val b2 = normalized.substring(7, 11)
            "+56 $d2 $b1 $b2"
        } else {
            "+56 $digits"
        }
    }

    fun filtrarNombre(input: String): String {
        return input.filter { it.isLetter() || it.isWhitespace() }.take(50)
    }

    fun validarNombre(input: String): String? {
        val limpio = input.trim()
        return when {
            limpio.isBlank() -> "El nombre es obligatorio"
            !limpio.all { it.isLetter() || it.isWhitespace() } -> "Solo se permiten letras y espacios"
            limpio.length > 50 -> "El nombre no puede superar los 50 caracteres"
            else -> null
        }
    }

    fun validarCorreo(input: String): String? {
        val limpio = input.trim()
        val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        return when {
            limpio.isBlank() -> "El correo es obligatorio"
            limpio.length > 80 -> "El correo no puede superar los 80 caracteres"
            !emailRegex.matches(limpio) -> "Formato de correo electrónico inválido"
            else -> null
        }
    }

    fun validarPass(input: String): String? {
        return when {
            input.length !in 6..30 -> "La contraseña debe tener entre 6 y 30 caracteres"
            else -> null
        }
    }

    fun validarDireccion(input: String): String? {
        val limpio = input.trim()
        return when {
            limpio.length !in 5..100 -> "La dirección debe tener entre 5 y 100 caracteres"
            else -> null
        }
    }
}
