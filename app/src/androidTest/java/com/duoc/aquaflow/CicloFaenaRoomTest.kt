package com.duoc.aquaflow

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.duoc.aquaflow.data.local.AquaFlowDatabase
import com.duoc.aquaflow.data.repository.PreChequeoRepository
import com.duoc.aquaflow.model.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class CicloFaenaRoomTest {
    @Test fun aperturaSeccionesDecisionYCierreSobrevivenReinicio() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val nombre = "ciclo-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, AquaFlowDatabase::class.java, nombre).build()
        try {
            val supervisor = Usuario("supervisor", "1234", Rol.SUPERVISOR)
            val jefe = Usuario("jefe", "1234", Rol.JEFE)
            var repo = PreChequeoRepository(db.preChequeoDao())
            val apertura = PreChequeo("f1", "Centro", "24/10/2026", "10:00", "Ana", "supervisor", true, true, true)
            repo.guardar(apertura)
            assertTrue(repo.observarFaenas(jefe).first().isEmpty())
            assertNull(repo.observarFaena("f1", jefe).first())
            assertEquals(1, repo.observarFaenas(supervisor).first().size)
            val intento = IntentoBloqueado(supervisor.nombre, 1795110000000, "Test de esfuerzo vencido", "Confirmar apertura")
            repo.registrarBloqueo(apertura, intento)
            repo.guardar(apertura.copy(hora = "10:30"))
            repo.guardar(apertura)
            assertEquals(listOf(intento), repo.observarFaena("f1", jefe).first()?.intentosBloqueados)
            repo.guardarChecklist("f1", ChecklistFaena("f1", listOf(ItemEquipamiento("1", "Equipo", "", EstadoEquipo.CUMPLE)), listOf("foto")))
            repo.guardarEncuesta("f1", EncuestaSalud(120, 80, 98, emptyList(), NivelSalud.NORMAL))
            repo.guardarAst("f1", FormularioAst("Limpieza", false, List(PREGUNTAS_AST.size) { true }, listOf(PasoAst("Tarea", "Peligro", "Control")), ResultadoAst.CUMPLE))
            repo.guardarTareas("f1", tareasCompletas())
            assertEquals(com.duoc.aquaflow.domain.GrupoFaena.ABIERTAS,
                com.duoc.aquaflow.domain.ReglasPanel.grupo(repo.observarFaenas(jefe).first().single()))
            repo.decidir("f1", RegistroDecision(Decision.AUTORIZADA, "Expediente revisado", "ignorado"), jefe)
            val inicios = listOf(async { runCatching { repo.iniciar("f1", supervisor) }.isSuccess },
                async { runCatching { repo.iniciar("f1", supervisor) }.isSuccess }).awaitAll()
            assertEquals(1, inicios.count { it })
            db.close()
            db = Room.databaseBuilder(context, AquaFlowDatabase::class.java, nombre).build()
            repo = PreChequeoRepository(db.preChequeoDao())
            assertEquals(EstadoFaena.EN_EJECUCION, repo.recuperarFaena("supervisor")!!.estado)
            val mediciones = MedicionesInmersion(20, 15.0, 25.0, 10.0, OrigenMedicion.CENSUS)
            repo.cerrar("f1", RegistroCierre(25, "Sin novedades", true, saludSalida = saludSalida(),
                mediciones = mediciones), supervisor)
            db.close()
            db = Room.databaseBuilder(context, AquaFlowDatabase::class.java, nombre).build()
            repo = PreChequeoRepository(db.preChequeoDao())
            val guardada = repo.recuperarFaena("supervisor")!!
            assertEquals(apertura, guardada.resumen.apertura)
            assertNotNull(guardada.resumen.checklist)
            assertNotNull(guardada.resumen.ast)
            assertNotNull(guardada.resumen.encuesta)
            assertEquals("jefe", guardada.decision!!.decididoPor)
            assertEquals("supervisor", guardada.cierre!!.cerradoPor)
            assertEquals(25, guardada.cierre.duracionMinutos)
            assertEquals(mediciones, guardada.cierre.mediciones)
            assertEquals(2, guardada.aHistorialItem().alertasVelocidad.size)
            assertEquals(listOf(intento), guardada.intentosBloqueados)
            assertEquals("supervisor", guardada.inicio!!.iniciadoPor)
            assertEquals(tareasCompletas(), guardada.resumen.tareas)
            assertEquals(120, guardada.resumen.encuesta!!.sistolica)
            assertEquals(saludSalida(), guardada.cierre.saludSalida)
            assertEquals(EstadoFaena.CERRADA, repo.observarFaenas(jefe).first().single().estado)
            assertTrue(runCatching { repo.cerrar("f1", RegistroCierre(30, "Otro cierre", true), jefe) }.isFailure)
        } finally { db.close(); context.deleteDatabase(nombre) }
    }
}
