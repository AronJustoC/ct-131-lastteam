package dev.aron.tareo.domain

import java.text.Normalizer
import java.time.LocalTime
import java.util.Locale

enum class TipoExcepcion { REFRIGERIO, RETIRO, HORAS_EXTRA, AUSENCIA_PARCIAL }

data class ExcepcionInterpretada(
    val persona: String,
    val trabajadorId: Long?,
    val tipo: TipoExcepcion?,
    val minutos: Int? = null,
    val hora: LocalTime? = null,
    val descripcion: String,
    val textoOriginal: String,
)

object InterpreteExcepciones {
    private val separadorFrases = Regex("[.!?;\\n]+")
    private val separadorPersonas = Regex("\\s*,\\s*|\\s+y\\s+", RegexOption.IGNORE_CASE)
    private val verbo = Regex(
        """\s+(?:tuvo|tuvieron|tomo|tomaron|se retiro|se retiraron|salio|salieron|trabajo|trabajaron|hizo|hicieron|se ausento|se ausentaron|falto|faltaron)(?:\s+|$)""",
    )
    private val duracion = Regex(
        """^(?:(?:solamente|solo|durante|por)\s+)*(\d+|[a-z]+(?:\s+y\s+[a-z]+)?)\s+(minutos?|horas?)(?:\s+(?:de\s+refrigerio|extras?))?$""",
    )
    private val hora = Regex(
        """\ba\s+las?\s+([a-z]+(?:\s+y\s+[a-z]+)?|\d{1,2})(?::(\d{2}))?(?:\s+de\s+la\s+(manana|tarde|noche))?$""",
    )
    private val signosDiacriticos = Regex("\\p{M}+")
    private val espacios = Regex("\\s+")
    private val unidades = listOf(
        "cero", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve",
        "diez", "once", "doce", "trece", "catorce", "quince", "dieciseis", "diecisiete",
        "dieciocho", "diecinueve", "veinte", "veintiuno", "veintidos", "veintitres",
        "veinticuatro", "veinticinco", "veintiseis", "veintisiete", "veintiocho", "veintinueve",
    )
    private val decenas = mapOf(
        "treinta" to 30, "cuarenta" to 40, "cincuenta" to 50, "sesenta" to 60,
        "setenta" to 70, "ochenta" to 80, "noventa" to 90,
    )

    fun interpretar(texto: String, trabajadores: List<Trabajador>): List<ExcepcionInterpretada> =
        texto.split(separadorFrases).map(String::trim).filter(String::isNotEmpty).flatMap { frase ->
            interpretarFrase(frase, texto, trabajadores)
        }

    private fun interpretarFrase(
        frase: String,
        original: String,
        trabajadores: List<Trabajador>,
    ): List<ExcepcionInterpretada> {
        val normalizada = normalizar(frase)
        val predicado = verbo.find(normalizada)
            ?: return listOf(pendiente(frase, original))
        // Se conserva el nombre tal como se escribió en la frase.
        val limite = verbo.find(quitarDiacriticos(frase.lowercase(Locale.ROOT)))?.range?.first
            ?: return listOf(pendiente(frase, original))
        val personas = frase.substring(0, limite).split(separadorPersonas).map(String::trim).filter(String::isNotEmpty)
        val contenido = normalizada.substring(predicado.range.last + 1).trim()
        val tipo = when {
            "refrigerio" in contenido -> TipoExcepcion.REFRIGERIO
            Regex("""\bhoras?\s+extras?\b""").containsMatchIn(contenido) -> TipoExcepcion.HORAS_EXTRA
            predicado.value.trim().startsWith("se retiro") ||
                predicado.value.trim().startsWith("se retiraron") ||
                predicado.value.trim().startsWith("salio") ||
                predicado.value.trim().startsWith("salieron") -> TipoExcepcion.RETIRO
            predicado.value.trim().startsWith("se ausent") ||
                predicado.value.trim().startsWith("falt") -> TipoExcepcion.AUSENCIA_PARCIAL
            else -> null
        }
        val minutos = when (tipo) {
            TipoExcepcion.REFRIGERIO -> if (contenido == "sin refrigerio") 0 else leerDuracion(contenido)
            TipoExcepcion.AUSENCIA_PARCIAL, TipoExcepcion.HORAS_EXTRA -> leerDuracion(contenido)
            else -> null
        }
        val retiro = if (tipo == TipoExcepcion.RETIRO) leerHora(contenido) else null
        val valor = when (tipo) {
            TipoExcepcion.REFRIGERIO -> minutos?.let { "Refrigerio de $it min" }
            TipoExcepcion.HORAS_EXTRA -> minutos?.let { "Horas extra por $it min" }
            TipoExcepcion.AUSENCIA_PARCIAL -> minutos?.let { "Ausencia parcial de $it min" }
            TipoExcepcion.RETIRO -> retiro?.let { "Retiro a las $it" }
            null -> null
        }
        return personas.ifEmpty { listOf(frase) }.map { persona ->
            val candidatos = trabajadores.filter { coincide(persona, it) }.distinctBy { it.id }
            val id = candidatos.singleOrNull()?.id
            val nota = when {
                candidatos.size > 1 -> "Selecciona entre trabajadores con el mismo nombre."
                id == null -> "No se encontró un trabajador con ese nombre."
                valor == null -> "Aclara el tipo de excepción, la hora o la duración."
                else -> null
            }
            ExcepcionInterpretada(
                persona = persona, trabajadorId = id, tipo = tipo, minutos = minutos, hora = retiro,
                descripcion = listOfNotNull(valor, nota).joinToString(" · "), textoOriginal = original,
            )
        }
    }

    private fun pendiente(frase: String, original: String) = ExcepcionInterpretada(
        persona = frase, trabajadorId = null, tipo = null,
        descripcion = "Aclara la persona y la excepción.", textoOriginal = original,
    )

    private fun coincide(persona: String, trabajador: Trabajador): Boolean {
        val buscada = normalizar(persona)
        val nombres = normalizar(trabajador.nombres)
        val apellidos = normalizar(trabajador.apellidos)
        return buscada in listOf(
            normalizar(trabajador.codigo), nombres, nombres.substringBefore(' '),
            "$nombres $apellidos".trim(), "$apellidos $nombres".trim(),
        )
    }

    private fun leerDuracion(texto: String): Int? {
        val coincidencia = duracion.matchEntire(texto) ?: return null
        val (cantidad, unidad) = coincidencia.destructured
        val numero = leerNumero(cantidad) ?: return null
        val maximo = if (unidad.startsWith("hora")) 24 else 24 * 60
        if (numero !in 0..maximo) return null
        return if (unidad.startsWith("hora")) numero * 60 else numero
    }

    private fun leerHora(texto: String): LocalTime? {
        val (cantidad, minuto, periodo) = hora.find(texto)?.destructured ?: return null
        val numero = leerNumero(cantidad) ?: return null
        val horas = when (periodo) {
            "manana" -> if (numero in 1..12) numero % 12 else return null
            "tarde" -> if (numero in 1..12) numero % 12 + 12 else return null
            "noche" -> if (numero in 1..12) if (numero == 12) 0 else numero + 12 else return null
            else -> if (numero in 0..23 && (minuto.isNotEmpty() || numero > 12)) numero else return null
        }
        val minutos = minuto.toIntOrNull() ?: 0
        if (minutos !in 0..59) return null
        return LocalTime.of(horas, minutos)
    }

    private fun leerNumero(texto: String): Int? {
        texto.toIntOrNull()?.let { return it }
        val partes = texto.split(" y ")
        if (partes.size == 2) {
            val decena = decenas[partes[0]] ?: return null
            val unidad = leerNumero(partes[1])?.takeIf { it in 1..9 } ?: return null
            return decena + unidad
        }
        return when (texto) {
            "un", "una" -> 1
            "veintiun", "veintiuna" -> 21
            else -> decenas[texto] ?: unidades.indexOf(texto).takeIf { it >= 0 }
        }
    }

    private fun quitarDiacriticos(texto: String) =
        Normalizer.normalize(texto, Normalizer.Form.NFD).replace(signosDiacriticos, "")

    private fun normalizar(texto: String) =
        quitarDiacriticos(texto.lowercase(Locale.ROOT)).trim().replace(espacios, " ")
}
