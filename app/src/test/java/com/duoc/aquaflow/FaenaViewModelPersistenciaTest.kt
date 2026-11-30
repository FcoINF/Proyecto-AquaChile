package com.duoc.aquaflow

import com.duoc.aquaflow.data.repository.PreChequeoRepository
import com.duoc.aquaflow.model.*
import com.duoc.aquaflow.model.ChecklistFaena
import com.duoc.aquaflow.model.Decision
import com.duoc.aquaflow.model.EncuestaSalud
import com.duoc.aquaflow.model.EstadoFaena
import com.duoc.aquaflow.model.NivelSalud
import com.duoc.aquaflow.model.PreChequeo
import com.duoc.aquaflow.model.RegistroDecision
import com.duoc.aquaflow.model.Rol
import com.duoc.aquaflow.model.Usuario
import com.duoc.aquaflow.viewmodel.DetalleAperturaViewModel
import com.duoc.aquaflow.viewmodel.FaenaViewModel
import com.duoc.aquaflow.viewmodel.HistorialViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FaenaViewModelPersistenciaTest {
    private val dispatcher = StandardTestDispatcher()
    private val supervisor = Usuario("supervisor", "1234", Rol.SUPERVISOR)
    private val jefe = Usuario("jefe", "1234", Rol.JEFE)
    private val encuesta = EncuestaSalud(120, 80, 98, emptyList(), NivelSalud.NORMAL)

    @Before fun preparar() { Dispatchers.setMain(dispatcher) }
    @After fun terminar() { Dispatchers.resetMain() }

    private fun faenaConfirmada(registro: RegistroMemoria?): FaenaViewModel {
        val vm = FaenaViewModel(BorradoresMemoria(), registro).apply { iniciar(supervisor) }
        vm.actualizar(
            PreChequeo("x", "Centro demo", "20/10/2026", "09:30", "Buzo demo", "supervisor", true, true, true)
        )
        assertTrue(vm.confirmarApertura())
        return vm
    }

    @Test fun guardaCadaSeccionConElIdDeLaFaena() = runTest {
        val registro = RegistroMemoria()
        val vm = faenaConfirmada(registro)
        val id = vm.ui.value.apertura.id
        vm.registrarChecklist(ChecklistFaena(id, emptyList()))
        advanceUntilIdle()
        vm.registrarEncuesta(encuesta)
        advanceUntilIdle()
        assertEquals(listOf("checklist:$id", "encuesta:$id"), registro.llamadas)
    }

    @Test fun sinAperturaConfirmadaNoGuardaNada() = runTest {
        val registro = RegistroMemoria()
        val vm = FaenaViewModel(BorradoresMemoria(), registro).apply { iniciar(supervisor) }
        assertFalse(vm.registrarEncuesta(encuesta))
        advanceUntilIdle()
        assertTrue(registro.llamadas.isEmpty())
    }

    @Test fun siFallaElGuardadoLosDatosSiguenEnPantallaYSeAvisa() = runTest {
        val registro = RegistroMemoria().apply { fallar = true }
        val vm = faenaConfirmada(registro)
        assertTrue(vm.registrarEncuesta(encuesta))
        advanceUntilIdle()
        assertEquals(encuesta, vm.ui.value.encuesta)
        assertNotNull(vm.ui.value.error)
    }

    @Test fun sinRegistroSigueFuncionandoSoloEnMemoria() {
        val vm = faenaConfirmada(null)
        assertTrue(vm.registrarEncuesta(encuesta))
        assertEquals(encuesta, vm.ui.value.encuesta)
    }

    @Test fun modoDemoOmiteEscriturasYPermiteRecorrerElFlujo() {
        val borradores = BorradoresMemoria().apply { fallar = true }
        val registro = RegistroMemoria().apply { fallar = true }
        val vm = FaenaViewModel(
            borradores = borradores,
            registro = registro,
            persistenciaHabilitada = false
        ).apply { iniciar(supervisor) }
        vm.actualizar(
            PreChequeo("x", "Centro demo", "20/10/2026", "09:30", "Buzo demo", "supervisor", true, true, true)
        )

        var avanzoAChecklist = false
        vm.guardarApertura(continuar = true) { avanzoAChecklist = true }
        assertTrue(avanzoAChecklist)
        assertNull(vm.ui.value.error)

        var avanzoASalud = false
        val id = vm.ui.value.apertura.id
        assertTrue(vm.registrarChecklist(ChecklistFaena(id, emptyList())) { avanzoASalud = true })
        assertTrue(avanzoASalud)
        assertTrue(registro.llamadas.isEmpty())
        assertNull(borradores.apertura)
    }

    @Test fun elHistorialMuestraElEstadoRealYFiltraPorEl() = runTest {
        val repo = PreChequeoRepository(DaoMemoria())
        repo.guardar(PreChequeo("f1", "Norte", "22/10/2026", "09:00", "Ana", "Luis"))
        repo.guardar(PreChequeo("f2", "Sur", "22/10/2026", "10:00", "Pedro", "Luis", true, true, true))
        repo.guardarChecklist("f2", ChecklistFaena("f2", listOf(ItemEquipamiento("1", "Equipo", "", EstadoEquipo.CUMPLE)), listOf("f1", "f2", "f3", "f4")))
        repo.guardarEncuesta("f2", encuesta)
        repo.guardarAst("f2", FormularioAst("Limpieza", false, List(PREGUNTAS_AST.size) { true }, listOf(PasoAst("Tarea", "Peligro", "Control")), ResultadoAst.CUMPLE))
        repo.guardarTareas("f2", tareasCompletas())
        repo.guardarDecision("f2", RegistroDecision(Decision.RECHAZADA, "Falla", "jefe"))
        val vm = HistorialViewModel(repo, jefe)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        advanceUntilIdle()
        assertEquals(
            mapOf("f2" to EstadoFaena.RECHAZADA),
            vm.state.value.faenas.associate { it.id to it.estado }
        )
        vm.onEstado(EstadoFaena.RECHAZADA)
        advanceUntilIdle()
        assertEquals(listOf("f2"), vm.state.value.faenas.map { it.id })
    }

    @Test fun elDetalleGuardaLaDecisionYMuestraElFallo() = runTest {
        val repo = PreChequeoRepository(DaoMemoria())
        // El jefe solo recibe expedientes completos para tomar una decisión.
        repo.guardar(PreChequeo("f1", "Norte", "22/10/2026", "09:00", "Ana", "Luis", true, true, true))
        repo.guardarChecklist("f1", ChecklistFaena("f1", listOf(ItemEquipamiento("1", "Equipo", "", EstadoEquipo.CUMPLE)), listOf("f1", "f2", "f3", "f4")))
        repo.guardarEncuesta("f1", encuesta)
        repo.guardarAst("f1", FormularioAst("Limpieza", false, List(PREGUNTAS_AST.size) { true }, emptyList(), ResultadoAst.CUMPLE))
        repo.guardarTareas("f1", tareasCompletas())
        val registro = RegistroMemoria()
        val vm = DetalleAperturaViewModel(repo, jefe, "f1", registro)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        advanceUntilIdle()
        assertNotNull(vm.state.value.faena)
        vm.decidir(RegistroDecision(Decision.AUTORIZADA, "Expediente revisado", "jefe"))
        advanceUntilIdle()
        assertEquals(listOf("decision:f1"), registro.llamadas)
        assertNull(vm.state.value.errorDecision)
        registro.fallar = true
        vm.decidir(RegistroDecision(Decision.AUTORIZADA, "Expediente revisado", "jefe"))
        advanceUntilIdle()
        assertNotNull(vm.state.value.errorDecision)
    }
}
