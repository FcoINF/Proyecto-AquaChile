package com.duoc.aquaflow

import com.duoc.aquaflow.data.local.AperturaEntity
import com.duoc.aquaflow.model.*
import org.junit.Assert.*
import org.junit.Test

class LimitesBuzoTest {
    private val fecha = "22/10/2026"

    @Test
    fun basicoSeBloqueaConUnaInmersionActivaAunqueAunNoTengaDuracion() {
        val estado = calcularEstadoDiarioBuzo(
            BuzosEjemplo.todos.first { it.id == "BUZO-1" },
            fecha,
            listOf(faena("faena-1", "BUZO-1", fecha, inicio = true))
        )

        assertTrue(estado.bloqueado)
        assertEquals(1, estado.inmersionesHoy)
        assertEquals(0, estado.minutosHoy)
        assertTrue(estado.motivoBloqueo.contains("inmersiones"))
    }

    @Test
    fun intermedioSeBloqueaAlAgotarLosMinutosAntesDelNumeroMaximoDeInmersiones() {
        val estado = calcularEstadoDiarioBuzo(
            BuzosEjemplo.todos.first { it.id == "BUZO-3" },
            fecha,
            listOf(faena("faena-1", "BUZO-3", fecha, duracion = 150))
        )

        assertTrue(estado.bloqueado)
        assertEquals(1, estado.inmersionesHoy)
        assertEquals(150, estado.minutosHoy)
        assertTrue(estado.motivoBloqueo.contains("minutos"))
    }

    @Test
    fun omiteLaFaenaActualYNoCuentaInmersionesDeOtraFechaEnElResumenDiario() {
        val estado = calcularEstadoDiarioBuzo(
            BuzosEjemplo.todos.first { it.id == "BUZO-1" },
            fecha,
            listOf(
                faena("actual", "BUZO-1", fecha, duracion = 90),
                faena("anterior", "BUZO-1", "21/10/2026", duracion = 50)
            ),
            aperturaActualId = "actual"
        )

        assertFalse(estado.bloqueado)
        assertEquals(0, estado.inmersionesHoy)
        assertEquals(0, estado.minutosHoy)
        assertEquals(1, estado.historial.size)
    }

    @Test
    fun categoriaSeConservaAlConvertirLaAperturaParaRoom() {
        val apertura = PreChequeo(
            id = "faena",
            buzoId = "BUZO-5",
            categoria = CategoriaBuzo.AVANZADO
        )

        assertEquals(CategoriaBuzo.AVANZADO, AperturaEntity.desde(apertura, 1L).aModelo().categoria)
    }

    private fun faena(
        id: String,
        buzoId: String,
        fecha: String,
        duracion: Int? = null,
        inicio: Boolean = duracion != null
    ) = FaenaGuardada(
        resumen = ResumenFaena(
            apertura = PreChequeo(
                id = id,
                fecha = fecha,
                buzoId = buzoId,
                buzoAsignado = BuzosEjemplo.todos.first { it.id == buzoId }.nombre,
                centroCultivo = "Centro de prueba"
            ),
            checklist = null,
            ast = null,
            encuesta = null
        ),
        inicio = if (inicio) RegistroInicio("Supervisor", 1L) else null,
        cierre = duracion?.let { RegistroCierre(it, "Observación", true, cerradoEn = 2L) }
    )
}
