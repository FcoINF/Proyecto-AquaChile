package com.duoc.aquaflow

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.duoc.aquaflow.model.*
import com.duoc.aquaflow.ui.screens.historial.DetalleFaenaScreen
import com.duoc.aquaflow.ui.theme.AquaFlowTheme
import com.duoc.aquaflow.viewmodel.ResumenFaenaViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class DetalleIncompletoUiTest {
    @get:Rule val compose = createComposeRule()
    @Test fun historialDeDevelopBloqueaAmbasDecisionesHastaConfirmarBorrador() {
        val c = ChecklistFaena("f1", listOf(ItemEquipamiento("1", "Equipo", "", EstadoEquipo.CUMPLE)), listOf("foto"))
        val r = mutableStateOf(ResumenFaena(
            PreChequeo("f1", "Centro", "25/10/2026", "10:00", "Ana", "Luis", true, true, true,
                meteorologia = CondicionesMaritimas(-42.0, -73.0, 1700000000000L, 1699999999000L, 0.8, 2.0, null, null)),
            c.copy(estado = EstadoSeccion.BORRADOR),
            FormularioAst("Limpieza", false, List(PREGUNTAS_AST.size) { true }, emptyList(), ResultadoAst.CUMPLE),
            EncuestaSalud(120, 80, 98, emptyList(), NivelSalud.NORMAL), tareasCompletas()
        ))
        val vm = ResumenFaenaViewModel().apply { cambiarMotivo("Antecedentes revisados") }
        var enviada: RegistroDecision? = null
        compose.setContent { AquaFlowTheme {
            DetalleFaenaScreen(vm, FaenaGuardada(r.value), Rol.JEFE, "jefe", { enviada = it }, {}, {})
        } }
        val lista = compose.onNode(hasScrollToNodeAction())
        val abrirClima = hasContentDescription("Expandir Meteorología marítima")
        lista.performScrollToNode(abrirClima)
        compose.onNodeWithText("Oleaje: 0,8 m", substring = true).assertDoesNotExist()
        compose.onNode(abrirClima).performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Oleaje: 0,8 m", substring = true))
        compose.onNodeWithText("Oleaje: 0,8 m", substring = true).assertIsDisplayed()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Estado: Borrador", substring = true))
        compose.onNodeWithText("Estado: Borrador", substring = true).assertIsDisplayed()
        val abrirAst = hasContentDescription("Expandir Análisis de seguridad (AST)")
        lista.performScrollToNode(abrirAst)
        compose.onNodeWithText("AST: Cumple").assertDoesNotExist()
        compose.onNode(abrirAst).performClick()
        lista.performScrollToNode(hasText("AST: Cumple"))
        val tipologia = compose.onNodeWithText("Limpieza").getUnclippedBoundsInRoot()
        val etiquetaAst = compose.onNodeWithText("AST: Cumple").getUnclippedBoundsInRoot()
        assertTrue("El título del AST debe ocupar una sola línea", tipologia.bottom - tipologia.top < 40.dp)
        assertTrue("El resultado debe quedar cerca de la tipología", etiquetaAst.top - tipologia.bottom in 0.dp..40.dp)
        val cerrarAst = hasContentDescription("Contraer Análisis de seguridad (AST)")
        lista.performScrollToNode(cerrarAst)
        compose.onNode(cerrarAst).performClick()
        compose.onNodeWithText("AST: Cumple").assertDoesNotExist()

        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Autorizar"))
        compose.onNodeWithText("Autorizar").assertIsNotEnabled()
        compose.onNodeWithText("Rechazar").assertIsNotEnabled()
        compose.runOnIdle { assertNull(enviada); r.value = r.value.copy(checklist = c) }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Autorizar"))
        compose.onNodeWithText("Autorizar").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(Decision.AUTORIZADA, enviada!!.decision) }
    }
}
