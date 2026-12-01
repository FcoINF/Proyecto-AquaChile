package com.duoc.aquaflow

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.duoc.aquaflow.model.*
import com.duoc.aquaflow.ui.screens.ResumenFaenaScreen
import com.duoc.aquaflow.ui.screens.SeccionResumen
import com.duoc.aquaflow.ui.theme.AquaFlowTheme
import com.duoc.aquaflow.viewmodel.ResumenFaenaViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ResumenIncompletoUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun ambosBotonesSeHabilitanSoloAlCompletarElExpediente() {
        val c = ChecklistFaena("f1", listOf(ItemEquipamiento("1", "Equipo", "", EstadoEquipo.CUMPLE)), listOf("foto"))
        val resumen = mutableStateOf(ResumenFaena(
            PreChequeo("f1", "Centro", "25/10/2026", "10:00", "Ana", "Luis", true, true, true),
            c.copy(estado = EstadoSeccion.BORRADOR),
            FormularioAst("Limpieza", false, List(PREGUNTAS_AST.size) { true }, listOf(PasoAst("Tarea", "Peligro", "Control")), ResultadoAst.CUMPLE),
            EncuestaSalud(120, 80, 98, emptyList(), NivelSalud.NORMAL), tareasCompletas()
        ))
        var enviada: RegistroDecision? = null
        val vm = ResumenFaenaViewModel().apply { cambiarMotivo("Antecedentes revisados") }
        compose.setContent { AquaFlowTheme {
            ResumenFaenaScreen(vm, resumen.value, null, Rol.JEFE, "jefe", { enviada = it }, {}, {})
        } }
        compose.onNodeWithText("Borrador").assertExists()
        compose.onNodeWithText("Faena: Revisión pendiente").assertIsDisplayed()
        compose.onNodeWithText("Autorizar").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Rechazar").assertIsNotEnabled()
        compose.runOnIdle { assertNull(enviada); resumen.value = resumen.value.copy(checklist = c) }
        compose.onNodeWithText("Autorizar").assertIsEnabled()
        compose.onNodeWithText("Rechazar").assertIsEnabled()
        compose.onNodeWithText("Autorizar").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(Decision.AUTORIZADA, enviada!!.decision) }
    }
    @Test fun cadaLapizAbreLaEdicionDeSuSeccionSinExpandirLaTarjeta() {
        val clima = CondicionesMaritimas(-42.0, -73.0, 1700000000000L, 1699999999000L, 1.5, 4.4, 186.0, 14.8)
        val apertura = PreChequeo("faena", "Centro Prueba", "30/11/2026", "09:30", "Buzo", "supervisor", meteorologia = clima)
        var seccion: SeccionResumen? = null
        val vm = ResumenFaenaViewModel()
        compose.setContent {
            AquaFlowTheme {
                ResumenFaenaScreen(
                    vm, ResumenFaena(apertura, null, null, null), null, Rol.SUPERVISOR,
                    "supervisor", {}, {}, {}, onEditar = { seccion = it }
                )
            }
        }

        compose.onNodeWithText("Oleaje").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("1,5 m").assertIsDisplayed()
        mapOf(
            "Apertura" to SeccionResumen.APERTURA,
            "Checklist de equipos" to SeccionResumen.EQUIPOS,
            "Evidencia fotográfica" to SeccionResumen.EVIDENCIA,
            "AST" to SeccionResumen.AST,
            "Salud" to SeccionResumen.SALUD,
            "Checklist de tareas" to SeccionResumen.TAREAS
        ).forEach { (titulo, destino) ->
            compose.onNodeWithContentDescription("Editar $titulo").performScrollTo().performClick()
            compose.runOnIdle { assertEquals(destino, seccion) }
            compose.onNodeWithContentDescription("Expandir $titulo").assertExists()
        }
        compose.onNodeWithContentDescription("Expandir Apertura").performScrollTo().performClick()
        compose.onNodeWithText("Centro de cultivo").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Centro Prueba").assertIsDisplayed()
    }

}
