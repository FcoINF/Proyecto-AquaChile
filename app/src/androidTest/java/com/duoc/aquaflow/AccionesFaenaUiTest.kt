package com.duoc.aquaflow

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.duoc.aquaflow.model.PREGUNTAS_AST
import com.duoc.aquaflow.ui.screens.AstScreen
import com.duoc.aquaflow.ui.screens.EncuestaSaludScreen
import com.duoc.aquaflow.ui.theme.AquaFlowTheme
import com.duoc.aquaflow.viewmodel.AstViewModel
import com.duoc.aquaflow.viewmodel.EncuestaSaludViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AccionesFaenaUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun losBotonesConservanElTamanoAlPasarDeEncuestaAAst() {
        val mostrarAst = mutableStateOf(false)
        val encuesta = EncuestaSaludViewModel()
        val ast = AstViewModel().apply {
            PREGUNTAS_AST.indices.forEach { responder(it, true) }
        }
        compose.setContent {
            AquaFlowTheme {
                if (mostrarAst.value) {
                    AstScreen(
                        vm = ast,
                        centro = "Centro",
                        fecha = "30/11/2026",
                        onGuardar = {},
                        onGuardarBorrador = {},
                        onVolver = {}
                    )
                } else {
                    EncuestaSaludScreen(
                        vm = encuesta,
                        buzo = "Buzo de prueba",
                        onGuardar = {},
                        onGuardarBorrador = {},
                        onVolver = {}
                    )
                }
            }
        }

        val avanceEncuesta = compose.onNodeWithText("Continuar a AST").fetchSemanticsNode().size
        val borradorEncuesta = compose.onNodeWithText("Guardar Borrador").fetchSemanticsNode().size
        compose.onNodeWithText("Continuar a AST").assertHeightIsEqualTo(48.dp)
        assertEquals(avanceEncuesta.height, borradorEncuesta.height)
        assertEquals(avanceEncuesta.width, borradorEncuesta.width)

        compose.runOnIdle { mostrarAst.value = true }
        val avanceAst = compose.onNodeWithText("Finalizar Checklist").fetchSemanticsNode().size
        val borradorAst = compose.onNodeWithText("Guardar Borrador").fetchSemanticsNode().size
        assertEquals(avanceEncuesta.height, avanceAst.height)
        assertEquals(avanceEncuesta.width, avanceAst.width)
        assertEquals(borradorEncuesta.height, borradorAst.height)
        assertEquals(borradorEncuesta.width, borradorAst.width)

        compose.onNodeWithText("Resultado del AST").performScrollTo().assertExists()
    }
}
