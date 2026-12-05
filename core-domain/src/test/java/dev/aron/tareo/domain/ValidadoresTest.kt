package dev.aron.tareo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadoresTest {

    @Test
    fun dniValido() {
        assertNull(Validadores.documento(TipoDocumento.DNI, "12345678"))
    }

    @Test
    fun dniInvalido() {
        assertNotNull(Validadores.documento(TipoDocumento.DNI, "1234567"))
        assertNotNull(Validadores.documento(TipoDocumento.DNI, "123456789"))
        assertNotNull(Validadores.documento(TipoDocumento.DNI, "1234567A"))
        assertNotNull(Validadores.documento(TipoDocumento.DNI, ""))
    }

    @Test
    fun carnetValidoEInvalido() {
        assertNull(Validadores.documento(TipoDocumento.CARNET_EXTRANJERIA, "A12345678"))
        assertNotNull(Validadores.documento(TipoDocumento.CARNET_EXTRANJERIA, "A1234"))
        assertNotNull(Validadores.documento(TipoDocumento.CARNET_EXTRANJERIA, "A1234-678"))
    }

    @Test
    fun celular() {
        assertNull(Validadores.celular("987654321"))
        assertNotNull(Validadores.celular("887654321"))
        assertNotNull(Validadores.celular("98765432"))
        assertNotNull(Validadores.celular("9876543210"))
        assertNotNull(Validadores.celular("98765432a"))
    }

    @Test
    fun correo() {
        assertNull(Validadores.correo("juan@ejemplo.com"))
        assertNotNull(Validadores.correo("juan@ejemplo"))
        assertNotNull(Validadores.correo("juan.ejemplo.com"))
        assertNotNull(Validadores.correo(""))
    }

    @Test
    fun textoRequerido() {
        assertNull(Validadores.textoRequerido("Obra Norte"))
        assertNotNull(Validadores.textoRequerido("   "))
    }

    @Test
    fun hayOnceEspecialidades() {
        assertEquals(11, Especialidades.TODAS.size)
        assertEquals(11, Especialidades.TODAS.toSet().size)
        assertEquals("Otras especialidades", Especialidades.TODAS.last())
    }

    @Test
    fun normalizarDocumento_quitaEspaciosYMayusculas() {
        assertEquals("AB1234567", normalizarDocumento(TipoDocumento.CARNET_EXTRANJERIA, "  ab1234567 "))
    }
}
