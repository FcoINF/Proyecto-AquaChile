package com.duoc.aquaflow.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duoc.aquaflow.domain.Reglas
import com.duoc.aquaflow.model.EncuestaSalud
import com.duoc.aquaflow.model.NivelSalud
import com.duoc.aquaflow.model.PREGUNTAS_SALUD
import com.duoc.aquaflow.ui.components.AquaSectionCard
import com.duoc.aquaflow.ui.components.BarraFaena
import com.duoc.aquaflow.ui.components.CampoSalud
import com.duoc.aquaflow.ui.theme.AquaAmbarEstado
import com.duoc.aquaflow.ui.theme.AquaAzulAccion
import com.duoc.aquaflow.ui.theme.AquaAzulAccionSuave
import com.duoc.aquaflow.ui.theme.AquaFlowTheme
import com.duoc.aquaflow.ui.theme.AquaGrisSuave
import com.duoc.aquaflow.ui.theme.AquaTextoSecundario
import com.duoc.aquaflow.viewmodel.EncuestaSaludViewModel

private val AzulAccion = AquaAzulAccion
private val GrisFondo = AquaGrisSuave
private val GrisTexto = AquaTextoSecundario

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EncuestaSaludScreen(
    ocupado: Boolean = false,
    errorExterno: String? = null,
    vm: EncuestaSaludViewModel,
    buzo: String,
    onGuardar: (EncuestaSalud) -> Unit,
    onGuardarBorrador: (EncuestaSalud) -> Unit,
    onVolver: () -> Unit,
    centroCultivo: String = "Centro sin asignar"
) {
    val ui by vm.ui.collectAsState()
    val respondidas = PREGUNTAS_SALUD.count { ui.respuestas[it] != null }

    com.duoc.aquaflow.ui.components.Guardando(ocupado)
    Scaffold(
        topBar = {
            BarraFaena(
                titulo = "Encuesta de salud",
                onVolver = onVolver,
                subtitulo = centroCultivo.ifBlank { "Centro sin asignar" },
                habilitada = !ocupado
            )
        },
        containerColor = GrisFondo,
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 28.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    enabled = !ocupado && respondidas == PREGUNTAS_SALUD.size,
                    onClick = { vm.guardar()?.let(onGuardar) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AzulAccion)
                ) { Text("Continuar a AST", fontWeight = FontWeight.Bold) }
                if (respondidas < PREGUNTAS_SALUD.size) {
                    Text(
                        "Responde las preguntas pendientes para continuar.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                (errorExterno ?: ui.error)?.let {
                    Text(
                        it,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                OutlinedButton(
                    enabled = !ocupado,
                    onClick = { onGuardarBorrador(vm.borrador()) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, AzulAccion),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AzulAccion)
                ) { Text("Guardar Borrador") }
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProgresoSalud()
            BuzoAsignadoCard(buzo)

            AquaSectionCard(title = "Signos vitales", icon = Icons.Default.FavoriteBorder) {
                MedicionSalud(
                    valor = ui.sistolica.takeUnless { it == "0" }.orEmpty(),
                    alCambiar = vm::cambiarSistolica,
                    etiqueta = "Presión sistólica (mmHg)",
                    nombreControl = "SISTÓLICA",
                    rango = Reglas.RANGO_SISTOLICA,
                    unidad = "mmHg",
                    fueraDeRango = ui.sistolicaFuera
                )
                MedicionSalud(
                    valor = ui.diastolica.takeUnless { it == "0" }.orEmpty(),
                    alCambiar = vm::cambiarDiastolica,
                    etiqueta = "Presión diastólica (mmHg)",
                    nombreControl = "DIASTÓLICA",
                    rango = Reglas.RANGO_DIASTOLICA,
                    unidad = "mmHg",
                    fueraDeRango = ui.diastolicaFuera
                )
                MedicionSalud(
                    valor = ui.saturacion.takeUnless { it == "0" }.orEmpty(),
                    alCambiar = vm::cambiarSaturacion,
                    etiqueta = "Saturación de oxígeno (SpO₂ %)",
                    nombreControl = "SPO2",
                    rango = Reglas.RANGO_SATURACION,
                    unidad = "%",
                    fueraDeRango = ui.saturacionFuera
                )
            }

            EncuestaPreventivaCard(ui.respuestas, respondidas, vm::responderPregunta)
            ResultadoSaludCard(
                nivel = ui.salud.takeIf { respondidas == PREGUNTAS_SALUD.size },
                alertas = ui.alertas.size,
                fueraDeRango = ui.sistolicaFuera || ui.diastolicaFuera || ui.saturacionFuera
            )
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun ProgresoSalud() {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
        shape = RoundedCornerShape(13.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(color = AzulAccion, shape = CircleShape) {
                    Text("3", color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
                }
                Text("FLUJO OPERATIVO DE FAENA", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text("Paso 3 de 5", style = MaterialTheme.typography.labelSmall, color = GrisTexto)
            }
            androidx.compose.material3.LinearProgressIndicator(
                progress = { 0.6f }, modifier = Modifier.fillMaxWidth(), color = AzulAccion,
                trackColor = Color(0xFFE5EAF0)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("3. ENCUESTA SALUD", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                Text("Sig: Formulario AST", style = MaterialTheme.typography.labelSmall, color = AquaTextoSecundario)
            }
        }
    }
}

@Composable
private fun BuzoAsignadoCard(buzo: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Surface(color = AquaAzulAccionSuave, shape = RoundedCornerShape(8.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = AzulAccion, modifier = Modifier.padding(7.dp).size(20.dp))
                }
                Column {
                    Text("BUZO ASIGNADO", style = MaterialTheme.typography.labelSmall, color = AzulAccion, fontWeight = FontWeight.Bold)
                    Text(buzo.ifBlank { "Buzo por asignar" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF172033))
                    Text("Buzo técnico de esta faena", style = MaterialTheme.typography.bodySmall, color = GrisTexto)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EtiquetaDatoBuzo("Buzo seleccionado", Color(0xFFE7F8F1), Color(0xFF047857), Modifier.weight(1f))
                EtiquetaDatoBuzo("Faena actual", AquaAzulAccionSuave, AzulAccion, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun EtiquetaDatoBuzo(texto: String, fondo: Color, textoColor: Color, modifier: Modifier = Modifier) {
    Surface(modifier, color = fondo, shape = RoundedCornerShape(7.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = textoColor, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
            Text(texto, color = textoColor, style = MaterialTheme.typography.labelSmall, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun MedicionSalud(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    nombreControl: String,
    rango: IntRange,
    unidad: String,
    fueraDeRango: Boolean
) {
    val numero = valor.toIntOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        CampoSalud(
            valor = valor,
            alCambiar = alCambiar,
            etiqueta = etiqueta,
            rango = "${rango.first}–${rango.last} $unidad",
            fueraDeRango = fueraDeRango,
            textStyle = MaterialTheme.typography.headlineSmall
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(
                enabled = numero != null && numero > rango.first,
                onClick = { numero?.let { alCambiar((it - 1).toString()) } }
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Disminuir $nombreControl")
            }
            IconButton(
                enabled = numero == null || numero < rango.last,
                onClick = { alCambiar((numero?.plus(1) ?: rango.first).toString()) }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Aumentar $nombreControl")
            }
        }
    }
}

@Composable
private fun EncuestaPreventivaCard(
    respuestas: Map<String, Boolean?>,
    respondidas: Int,
    onResponder: (String, Boolean) -> Unit
) {
    AquaSectionCard(
        title = "Encuesta preventiva",
        subtitle = "$respondidas de ${PREGUNTAS_SALUD.size} preguntas respondidas",
        icon = Icons.Default.Shield
    ) {
        PREGUNTAS_SALUD.forEachIndexed { index, pregunta ->
            if (index > 0) HorizontalDivider()
            val respuesta = respuestas[pregunta]
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${index + 1}. $pregunta", style = MaterialTheme.typography.bodyLarge)
                Row(
                    modifier = Modifier.fillMaxWidth().selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RespuestaSalud("Sí", respuesta == true, Modifier.weight(1f).testTag("pregunta-$index-si")) {
                        onResponder(pregunta, true)
                    }
                    RespuestaSalud("No", respuesta == false, Modifier.weight(1f).testTag("pregunta-$index-no")) {
                        onResponder(pregunta, false)
                    }
                }
                if (respuesta == false) {
                    Text("Respuesta con alerta. Requiere revisión.", color = AquaAmbarEstado, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun RespuestaSalud(texto: String, seleccionada: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    val afirmativa = texto != "No"
    val fondo = when {
        !seleccionada -> colores.surfaceVariant
        afirmativa -> colores.tertiaryContainer
        else -> colores.primaryContainer
    }
    val contenido = when {
        !seleccionada -> colores.onSurfaceVariant
        afirmativa -> colores.onTertiaryContainer
        else -> colores.onPrimaryContainer
    }
    Surface(
        modifier = modifier.heightIn(min = 48.dp).selectable(
            selected = seleccionada,
            onClick = onClick,
            role = Role.RadioButton
        ),
        color = fondo,
        contentColor = contenido,
        border = BorderStroke(1.dp, if (seleccionada) colores.primary else colores.outlineVariant),
        shape = MaterialTheme.shapes.small
    ) {
        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (afirmativa) Icons.Default.CheckCircle else Icons.Default.Cancel,
                contentDescription = if (afirmativa) "Check positivo de Sí" else "X de No",
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(texto, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ResultadoSaludCard(nivel: NivelSalud?, alertas: Int, fueraDeRango: Boolean) {
    val color = when (nivel) {
        NivelSalud.NORMAL -> MaterialTheme.colorScheme.onTertiaryContainer
        NivelSalud.ATENCION -> AquaAmbarEstado
        NivelSalud.CRITICO -> MaterialTheme.colorScheme.error
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    AquaSectionCard(title = "Resultado de la evaluación", icon = Icons.Default.FavoriteBorder) {
        Column(
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(nivel?.texto ?: "Evaluación pendiente", color = color, style = MaterialTheme.typography.titleLarge)
            if (fueraDeRango) {
                Text("Revisa las mediciones marcadas.", color = MaterialTheme.colorScheme.error)
            } else if (nivel == null) {
                Text("Completa los signos vitales y responde todas las preguntas.")
            }
            if (alertas > 0) {
                Text(
                    if (alertas == 1) "1 respuesta con alerta" else "$alertas respuestas con alerta",
                    color = AquaAmbarEstado,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 850)
@Composable
fun EncuestaSaludScreenPreview() {
    AquaFlowTheme {
        EncuestaSaludScreen(
            vm = EncuestaSaludViewModel(),
            buzo = "Buzo Demo Alfa",
            onGuardar = {},
            onGuardarBorrador = {},
            onVolver = {},
            centroCultivo = "Centro Demo Aurora - Jaula 04"
        )
    }
}