package com.duoc.aquaflow

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.test.platform.app.InstrumentationRegistry
import com.duoc.aquaflow.data.local.EvidenciasFotos
import com.duoc.aquaflow.model.EstadoEquipo
import com.duoc.aquaflow.model.ItemEquipamiento
import com.duoc.aquaflow.model.ChecklistFaena
import com.duoc.aquaflow.model.FichaBuzo
import com.duoc.aquaflow.ui.components.EvidenciasGaleria
import com.duoc.aquaflow.ui.components.ItemChecklist
import com.duoc.aquaflow.ui.screens.ChecklistScreenContent
import com.duoc.aquaflow.ui.theme.AquaFlowTheme
import org.junit.Rule
import org.junit.Test

class ChecklistEvidenciasUiTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun unBotonAvanzaDeLaFotoTecnicaALaDeReserva() {
        val titular = mutableStateOf(false)
        val reserva = mutableStateOf(false)
        compose.setContent {
            AquaFlowTheme {
                ItemChecklist(
                    item = ItemEquipamiento("1", "Maleta", "", EstadoEquipo.CUMPLE),
                    fotoCapturada = titular.value,
                    onEstadoCambiado = {},
                    onTomarFoto = { titular.value = true },
                    buzoTitular = "Alfa",
                    buzoReserva = "Bravo",
                    fotoReservaCapturada = reserva.value,
                    onTomarFotoReserva = { reserva.value = true }
                )
            }
        }
        compose.onAllNodesWithText("Tomar foto").assertCountEquals(1)
        compose.onNodeWithText("Buzo técnico · Alfa").assertExists()
        compose.onNodeWithText("0 de 2").performClick()
        compose.onNodeWithText("Buzo de reserva · Bravo").assertExists()
        compose.onNodeWithText("1 de 2").performClick()
        compose.onNodeWithText("2 de 2").performClick()
        compose.onNodeWithText("¿Qué foto quieres volver a tomar?").assertExists()
    }

    @Test
    fun previsualizaLasDosFotosDelMismoEquipo() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val captura = EvidenciasFotos.crear(context)
        val reserva = EvidenciasFotos.crear(context)
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        try {
            for (uri in listOf(captura, reserva)) {
                requireNotNull(context.contentResolver.openOutputStream(uri)).use {
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            }
            val buzoReserva = FichaBuzo("BUZO-2", "Bravo")
            val equipo = ItemEquipamiento("1", "Maleta", "", EstadoEquipo.CUMPLE)
            val checklist = ChecklistFaena(
                "f1", listOf(equipo), listOf(captura.toString(), reserva.toString()),
                fotosPorEquipo = mapOf("1" to captura.toString()), buzoReservaId = buzoReserva.id,
                fotosReservaPorEquipo = mapOf("1" to reserva.toString())
            )
            compose.setContent {
                AquaFlowTheme { EvidenciasGaleria(checklist, "Alfa", buzoReserva) }
            }
            compose.onNodeWithText("Ver evidencias").performClick()
            val enDialogo = hasAnyAncestor(isDialog())
            compose.onNode(hasText("Buzo técnico · Alfa") and enDialogo).assertExists()
            compose.onNode(hasText("Buzo de reserva · Bravo") and enDialogo).assertExists()
            compose.waitUntil(timeoutMillis = 5_000) {
                compose.onAllNodesWithText("Cargando…").fetchSemanticsNodes().isEmpty()
            }
            compose.onNode(hasContentDescription("Foto de Buzo de reserva · Bravo") and enDialogo).performClick()
            compose.onNodeWithText("Maleta · Buzo de reserva · Bravo").assertExists()
            compose.onNodeWithContentDescription("Cerrar imagen").performClick()
            compose.onNodeWithContentDescription("Cerrar evidencias").performClick()
        } finally {
            bitmap.recycle()
            EvidenciasFotos.descartar(context, captura)
            EvidenciasFotos.descartar(context, reserva)
        }
    }

    @Test
    fun evidenciaMuestraNombreYCategoriaDelEquipo() {
        val referencia = "content://aquaflow/evidencia-maleta"
        val equipo = ItemEquipamiento(
            id = "1",
            titulo = "Maleta de Suministro de Aire",
            descripcion = "Verificación del suministro primario.",
            estado = EstadoEquipo.CUMPLE,
            categoria = "EQUIPO 01 • SUMINISTRO PRIMARIO",
            badge = "FOTO OBLIGATORIA"
        )

        compose.setContent {
            AquaFlowTheme {
                ChecklistScreenContent(
                    ocupado = false,
                    error = null,
                    items = listOf(equipo),
                    fotos = listOf(referencia),
                    fotosPorEquipo = mapOf(equipo.id to referencia),
                    onEstadoCambiado = { _, _ -> },
                    onTomarFotoClick = {},
                    onQuitarFoto = {},
                    onGuardarClick = {},
                    onGuardarBorradorClick = {},
                    onVolver = {}
                )
            }
        }

        compose.onNodeWithText("Volver a tomar foto").assertExists()
        compose.onNodeWithText("Ver evidencias").performScrollTo().assertExists()
        compose.onAllNodesWithText("Maleta de Suministro de Aire").assertCountEquals(2)
        compose.onAllNodesWithText("EQUIPO 01 • SUMINISTRO PRIMARIO").assertCountEquals(2)
    }

    @Test
    fun equipoRojoDeshabilitaContinuidadAunqueTengaEvidencia() {
        val referencia = "content://aquaflow/evidencia-maleta"
        val equipo = ItemEquipamiento("1", "Maleta de aire", "Crítica", EstadoEquipo.NO_CUMPLE)
        compose.setContent {
            AquaFlowTheme {
                ChecklistScreenContent(
                    false, null, listOf(equipo), listOf(referencia), mapOf("1" to referencia),
                    { _, _ -> }, {}, {}, {}, {}, {}
                )
            }
        }
        compose.onNodeWithText("Continuar a Salud").assertIsNotEnabled()
        compose.onNodeWithText("Equipo crítico sin conformidad: Maleta de aire.", substring = true).assertExists()
    }
}
