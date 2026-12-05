package dev.aron.tareo.domain.casos

import dev.aron.tareo.domain.*
import java.time.LocalDate
import java.time.LocalDateTime

fun trabajador(id: Long = 1, whatsapp: Boolean = true, estado: EstadoRegistro = EstadoRegistro.CONFIRMADO) = Trabajador(
    id = id, codigo = "T$id", apellidos = "Perez", nombres = "Juan", tipoDocumento = TipoDocumento.DNI,
    numeroDocumento = "1234567$id", celular = "912345678", celularWhatsapp = whatsapp, correo = "",
    especialidad = "Pintura", rango = Rango.OFICIAL, estado = estado,
)

class FakeTrabajadores(vararg inicial: Trabajador) : TrabajadorRepositorio {
    val datos = inicial.associateBy { it.id }.toMutableMap()
    override suspend fun buscar(texto: String) = datos.values.filter { it.nombres.contains(texto, true) || it.numeroDocumento.contains(texto) }
    override suspend fun obtener(id: Long) = datos[id]
    override suspend fun registrar(trabajador: Trabajador): ResultadoRegistro {
        if (datos.values.any { it.numeroDocumento == trabajador.numeroDocumento }) return ResultadoRegistro.DocumentoDuplicado
        val id = (datos.keys.maxOrNull() ?: 0) + 1
        datos[id] = trabajador.copy(id = id)
        return ResultadoRegistro.Ok(id)
    }
}

class FakeAsistencias : AsistenciaRepositorio {
    val datos = mutableListOf<Asistencia>()
    override suspend fun abierta(trabajadorId: Long) = datos.lastOrNull { it.trabajadorId == trabajadorId && it.salidaReal == null }
    override suspend fun obtener(id: Long) = datos.firstOrNull { it.id == id }
    override suspend fun porFecha(fecha: LocalDate) = datos.filter { it.fechaIngreso == fecha }
    override suspend fun registrarIngreso(trabajadorId: Long, obra: String, ingresoReal: LocalDateTime, jornada: Jornada, evidencia: String?): Long {
        val id = datos.size + 1L
        datos += Asistencia(id, trabajadorId, obra, Calculo.fechaJornadaPara(jornada, ingresoReal), ingresoReal)
        return id
    }
    override suspend fun registrarSalida(asistenciaId: Long, salidaReal: LocalDateTime, evidencia: String?) {
        datos.replaceAll { if (it.id == asistenciaId) it.copy(salidaReal = salidaReal) else it }
    }
}

class FakeEpp : EppRepositorio {
    val datos = mutableListOf<VerificacionEpp>()
    override suspend fun guardar(verificaciones: List<VerificacionEpp>) { datos += verificaciones }
    override suspend fun porAsistencia(asistenciaId: Long) = datos.filter { it.asistenciaId == asistenciaId }
}

val DIA: LocalDate = LocalDate.of(2026, 3, 10)
fun hora(h: Int, m: Int = 0, dia: LocalDate = DIA): LocalDateTime = dia.atTime(h, m)
