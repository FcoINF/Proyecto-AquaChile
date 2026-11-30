package com.duoc.aquaflow.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duoc.aquaflow.model.FormularioAst
import com.duoc.aquaflow.model.PREGUNTAS_AST
import com.duoc.aquaflow.model.TIPOLOGIAS_AST
import com.duoc.aquaflow.ui.components.BarraFaena
import com.duoc.aquaflow.ui.theme.AquaAzulAccion
import com.duoc.aquaflow.ui.theme.AquaFlowTheme
import com.duoc.aquaflow.ui.theme.AquaTextoSecundario
import com.duoc.aquaflow.viewmodel.AstViewModel
import kotlinx.coroutines.launch

private val AzulAst = AquaAzulAccion
private val FondoAst = Color(0xFFF4F6FA)

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AstScreen(
    ocupado: Boolean = false,
    errorExterno: String? = null,
    vm: AstViewModel,
    centro: String,
    fecha: String,
    onGuardar: (FormularioAst) -> Unit,
    onGuardarBorrador: (FormularioAst) -> Unit,
    onVolver: () -> Unit,
    onBloqueo: ((String) -> Unit)? = null,
    mensaje: String? = null
) {
    val ui by vm.ui.collectAsState()
    val alcance = rememberCoroutineScope()
    val focoTipologia = remember { BringIntoViewRequester() }
    val focosPreguntas = remember { List(PREGUNTAS_AST.size) { BringIntoViewRequester() } }
    val primeraSinRespuesta = PREGUNTAS_AST.indices.firstOrNull { ui.respuestas.getOrNull(it) == null }
    val primeraCritica = PREGUNTAS_AST.indices.firstOrNull {
        PREGUNTAS_AST[it].critica && ui.respuestas.getOrNull(it) == false
    }
    val primeraPreguntaInvalida = primeraSinRespuesta ?: primeraCritica
    com.duoc.aquaflow.ui.components.Guardando(ocupado)

    Scaffold(
        topBar = {
            BarraFaena(
                titulo = "Formulario AST",
                onVolver = onVolver,
                subtitulo = centro.ifBlank { "Centro sin asignar" },
                habilitada = !ocupado
            )
        },
        containerColor = FondoAst,
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 40.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    enabled = !ocupado,
                    onClick = {
                        val bloqueos = com.duoc.aquaflow.domain.ReglasAst.condicionesCriticasIncumplidas(ui.respuestas)
                        if (bloqueos.isNotEmpty()) onBloqueo?.invoke(bloqueos.joinToString(" "))
                        val formulario = vm.guardar()
                        if (formulario != null) {
                            onGuardar(formulario)
                        } else {
                            val destino = if (ui.tipologia.isBlank()) focoTipologia
                                else primeraPreguntaInvalida?.let { focosPreguntas[it] }
                            if (destino != null) alcance.launch { destino.bringIntoView() }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AzulAst)
                ) { Text("Finalizar Checklist", fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    enabled = !ocupado,
                    onClick = { onGuardarBorrador(vm.borrador()) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp),
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, AzulAst),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AzulAst)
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
                .padding(horizontal = 19.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProgresoAst()
            (errorExterno ?: ui.error)?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Card(
                modifier = Modifier.bringIntoViewRequester(focoTipologia),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("1. Antecedentes Generales", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF172033))
                    Text("Selecciona la tipología de la tarea", style = MaterialTheme.typography.bodySmall, color = AquaTextoSecundario, fontSize = 12.sp)
                    Spacer(Modifier.height(1.dp))
                    TIPOLOGIAS_AST.forEach { tipo ->
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(enabled = !ocupado) { vm.elegirTipologia(tipo) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = ui.tipologia == tipo,
                                onClick = { if (!ocupado) vm.elegirTipologia(tipo) },
                                modifier = Modifier.padding(end = 2.dp),
                                colors = RadioButtonDefaults.colors(selectedColor = AzulAst)
                            )
                            Text(tipo, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF172033), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("2. Chequeo Inicial", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF172033))
                        Text("Verifica cada condición antes de continuar", style = MaterialTheme.typography.bodySmall, color = AquaTextoSecundario, fontSize = 12.sp)
                    }
                    PREGUNTAS_AST.forEachIndexed { indice, pregunta ->
                        val invalida = ui.error != null && ui.tipologia.isNotBlank() && indice == primeraPreguntaInvalida
                        val respuesta = ui.respuestas.getOrNull(indice) == true
                        Card(
                            modifier = Modifier.fillMaxWidth().bringIntoViewRequester(focosPreguntas[indice]).clickable(enabled = !ocupado) { vm.responder(indice, !respuesta) },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F9FB)),
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, if (invalida) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(0.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    pregunta.texto,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (invalida) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                                Switch(
                                    checked = respuesta,
                                    onCheckedChange = { if (!ocupado) vm.responder(indice, it) },
                                    thumbContent = if (respuesta) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
                                    } else null,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFF07966D),
                                        checkedIconColor = Color(0xFF07966D),
                                        uncheckedThumbColor = Color(0xFF929292),
                                        uncheckedTrackColor = Color(0xFFF5F5F5),
                                        uncheckedBorderColor = Color(0xFFAAAAAA)
                                    )
                                )
                            }
                        }
                    }
                }
            }

            ui.resultado?.let { com.duoc.aquaflow.ui.components.SemaforoAst(it) }
            mensaje?.let { Text(it) }
            Spacer(Modifier.height(1.dp))
        }
    }
}

@Composable
private fun ProgresoAst() {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(color = AzulAst, shape = CircleShape) {
                    Text("4", color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
                }
                Text("FLUJO OPERATIVO DE FAENA", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Paso 4 de 5", style = MaterialTheme.typography.labelMedium, color = AquaTextoSecundario)
            }
            LinearProgressIndicator(progress = { 0.8f }, modifier = Modifier.fillMaxWidth(), color = AzulAst, trackColor = Color(0xFFE5EAF0))
            Text("4. FORMULARIO AST", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF172033), fontSize = 12.sp)
        }
    }
}

@Preview(showBackground = true, widthDp = 286, heightDp = 844)
@Composable
fun AstScreenPreview() {
    AquaFlowTheme {
        AstScreen(
            vm = AstViewModel(),
            centro = "Centro Ang... - Jaula 24",
            fecha = "20/10/2026",
            onGuardar = {},
            onGuardarBorrador = {},
            onVolver = {}
        )
    }
}