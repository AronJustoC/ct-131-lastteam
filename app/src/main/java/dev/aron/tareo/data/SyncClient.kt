package dev.aron.tareo.data

import android.content.Context
import dev.aron.tareo.BuildConfig
import dev.aron.tareo.domain.EstadoRegistro
import dev.aron.tareo.ui.FilaCierre
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class TrabajadorRemoto(
    val codigo: String,
    val nombre: String,
    val ingreso: String?,
    val salida: String?,
    val descansoMin: Int,
    val origenSalida: String,
    val esAltaProvisional: Boolean,
)

data class IncidenciaRemota(
    val id: String,
    val trabajador: String,
    val incidencia: String,
    val estado: String,
    val minutosPropuestos: Int,
    val motivo: String,
)

data class EstadoRemotoBot(
    val obra: String,
    val fecha: String,
    val jornada: String,
    val revision: Int,
    val estadoCierre: String,
    val incidenciasPendientes: Int,
    val trabajadores: List<TrabajadorRemoto>,
    val incidencias: List<IncidenciaRemota>,
)

/** Guarda la URL y clave opcional de la API puente para poder cambiarlas sin recompilar el APK. */
object SyncPreferencias {
    private const val PREFS = "tareo_bot_sync"
    private const val KEY_URL = "sync_api_url"
    private const val KEY_API_KEY = "sync_api_key"

    fun obtenerUrl(ctx: Context): String {
        val guardada = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_URL, "").orEmpty().trim()
        return guardada.ifBlank { BuildConfig.SYNC_API_URL.trim() }
    }

    fun guardarUrl(ctx: Context, url: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_URL, url.trim()).apply()
    }

    fun obtenerApiKey(ctx: Context): String {
        val guardada = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_API_KEY, "").orEmpty().trim()
        return guardada.ifBlank { BuildConfig.SYNC_API_KEY.trim() }
    }
}

/**
 * Cliente HTTP ligero (sin librerías externas) para sincronizar bidireccionalmente
 * la app Android "Tareo en obra" con api_sync.py y el bot de Telegram.
 */
object SyncClient {

    suspend fun subirCierreAlBot(
        baseUrl: String,
        fecha: String,
        filas: List<FilaCierre>,
        jornada: String = if (BuildConfig.DEMO_MODE) "Nocturna B" else "Diurna",
        chatId: Long? = null,
        apiKey: String? = null,
        notificarTelegram: Boolean = true,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val urlLimpia = baseUrl.trim().trimEnd('/')
            require(urlLimpia.startsWith("http://") || urlLimpia.startsWith("https://")) {
                "Configura una URL válida (ej. https://tu-tunel.trycloudflare.com)"
            }
            require(filas.isNotEmpty()) { "No hay asistencias para sincronizar." }

            val registros = JSONArray()
            filas.forEach { f ->
                val t = f.trabajador
                val a = f.asistencia
                registros.put(
                    JSONObject().apply {
                        put("codigo", t.codigo)
                        put("apellidos", t.apellidos)
                        put("nombres", t.nombres)
                        put("obra", a.obra)
                        put("jornada", jornada)
                        put("ingreso_real", a.ingresoReal.toString())
                        put("salida_real", a.salidaReal?.toString() ?: "")
                        put("estado", if (t.estado == EstadoRegistro.CONFIRMADO) "completo" else "provisional")
                        put("evidencia_ingreso", a.evidenciaIngreso ?: "")
                        put("evidencia_salida", a.evidenciaSalida ?: "")
                        put("especialidad", t.especialidad)
                        put("rango", t.rango?.name ?: "")
                    },
                )
            }

            val body = JSONObject().apply {
                if (chatId != null) put("chat_id", chatId)
                put("obra", filas.first().asistencia.obra)
                put("fecha", fecha)
                put("jornada", jornada)
                put("notificar_telegram", notificarTelegram)
                put("registros", registros)
            }

            val url = URL("$urlLimpia/api/tareo/sync")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                if (!apiKey.isNullOrBlank()) {
                    setRequestProperty("X-API-Key", apiKey)
                }
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val respuestaTexto = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                error("Error HTTP $code: $respuestaTexto")
            }

            val json = JSONObject(respuestaTexto)
            val resumen = json.getJSONObject("resumen")
            val total = resumen.optInt("total_trabajadores", filas.size)
            val rev = json.optInt("revision", 1)
            "Sincronizado con el Bot ($total trabajadores · R$rev)"
        }
    }

    suspend fun descargarEstadoDelBot(
        baseUrl: String,
        chatId: Long? = null,
        apiKey: String? = null,
    ): Result<EstadoRemotoBot> = withContext(Dispatchers.IO) {
        runCatching {
            val urlLimpia = baseUrl.trim().trimEnd('/')
            require(urlLimpia.startsWith("http://") || urlLimpia.startsWith("https://")) {
                "Configura una URL válida (ej. https://tu-tunel.trycloudflare.com)"
            }
            val query = if (chatId != null) "?chat_id=$chatId" else ""
            val url = URL("$urlLimpia/api/tareo/estado$query")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 15_000
                if (!apiKey.isNullOrBlank()) {
                    setRequestProperty("X-API-Key", apiKey)
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val respuestaTexto = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            conn.disconnect()

            if (code !in 200..299) {
                error("Error HTTP $code: $respuestaTexto")
            }

            val json = JSONObject(respuestaTexto)
            val kpis = json.optJSONObject("kpis") ?: JSONObject()

            val listaTrab = mutableListOf<TrabajadorRemoto>()
            val arrTrab = json.optJSONArray("trabajadores") ?: JSONArray()
            for (i in 0 until arrTrab.length()) {
                val o = arrTrab.getJSONObject(i)
                listaTrab += TrabajadorRemoto(
                    codigo = o.optString("codigo"),
                    nombre = o.optString("nombre"),
                    ingreso = o.optString("ingreso").ifBlank { null },
                    salida = o.optString("salida").ifBlank { null },
                    descansoMin = o.optInt("descanso_min", 0),
                    origenSalida = o.optString("origen_salida"),
                    esAltaProvisional = o.optBoolean("es_alta_provisional", false),
                )
            }

            val listaInc = mutableListOf<IncidenciaRemota>()
            val arrInc = json.optJSONArray("incidencias") ?: JSONArray()
            for (i in 0 until arrInc.length()) {
                val o = arrInc.getJSONObject(i)
                listaInc += IncidenciaRemota(
                    id = o.optString("ID"),
                    trabajador = o.optString("Trabajador"),
                    incidencia = o.optString("Incidencia"),
                    estado = o.optString("Estado"),
                    minutosPropuestos = o.optInt("Minutos propuestos", 0),
                    motivo = o.optString("Motivo"),
                )
            }

            EstadoRemotoBot(
                obra = json.optString("obra"),
                fecha = json.optString("fecha"),
                jornada = json.optString("jornada"),
                revision = json.optInt("revision", 1),
                estadoCierre = json.optString("estado_cierre", "Abierto"),
                incidenciasPendientes = kpis.optInt("incidencias_pendientes", 0),
                trabajadores = listaTrab,
                incidencias = listaInc,
            )
        }
    }
}
