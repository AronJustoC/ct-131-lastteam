package dev.aron.tareo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime

class InterpreteExcepcionesTest {
    @Test fun interpretaRefrigerioYRetiroConservandoTextoLiteral() {
        val texto = " Luis tuvo solamente treinta minutos de refrigerio; Marco se retiró a las tres de la tarde."
        val (luis, marco) = InterpreteExcepciones.interpretar(
            texto, listOf(persona(10, "Luis"), persona(20, "Marco")),
        )
        assertEquals(TipoExcepcion.REFRIGERIO, luis.tipo)
        assertEquals(30, luis.minutos)
        assertEquals(10L, luis.trabajadorId)
        assertEquals(TipoExcepcion.RETIRO, marco.tipo)
        assertEquals(LocalTime.of(15, 0), marco.hora)
        assertEquals(texto, luis.textoOriginal)
        assertEquals(texto, marco.textoOriginal)
    }

    @Test fun dejaPendienteSoloElHomónimo() {
        val texto = "César y José trabajaron dos horas extra"
        val (cesar, jose) = InterpreteExcepciones.interpretar(
            texto, listOf(persona(10, "César"), persona(20, "José"), persona(30, "José")),
        )
        assertEquals(10L, cesar.trabajadorId)
        assertEquals(TipoExcepcion.HORAS_EXTRA, cesar.tipo)
        assertEquals(120, cesar.minutos)
        assertEquals("José", jose.persona)
        assertNull(jose.trabajadorId)
        assertEquals(texto, jose.textoOriginal)
    }

    @Test fun noInfiereHoraSinPeriodoODuracionDesconocida() {
        val (retiro, pausa) = InterpreteExcepciones.interpretar(
            "Ana se retiró a las tres; Ana tuvo apenas un rato de refrigerio",
            listOf(persona(10, "Ana")),
        )
        assertNull(retiro.hora)
        assertNull(pausa.minutos)
    }

    private fun persona(id: Long, nombre: String) = Trabajador(
        id = id, codigo = "DEMO-$id", apellidos = "Demo $id", nombres = nombre,
        tipoDocumento = TipoDocumento.DNI, numeroDocumento = "", celular = "",
        celularWhatsapp = false, correo = "", especialidad = "", rango = null,
        estado = EstadoRegistro.PROVISIONAL,
    )
}
