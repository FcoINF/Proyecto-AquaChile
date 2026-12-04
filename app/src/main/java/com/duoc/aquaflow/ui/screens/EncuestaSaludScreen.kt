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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duoc.aquaflow.domain.Reglas
import com.duoc.aquaflow.model.EncuestaSalud
import com.duoc.aquaflow.model.EncuestaReserva
import com.duoc.aquaflow.model.FichaBuzo
import com.duoc.aquaflow.model.NivelSalud
import com.duoc.aquaflow.model.PREGUNTAS_SALUD
import com.duoc.aquaflow.ui.components.AccionBorradorFaena
import com.duoc.aquaflow.ui.components.AccionFaena
import com.duoc.aquaflow.ui.components.AquaSectionCard
import com.duoc.aquaflow.ui.components.BarraFaena
import com.duoc.aquaflow.ui.components.PieAccionesFaena
import com.duoc.aquaflow.ui.components.SemaforoSalud
import com.duoc.aquaflow.ui.theme.AquaAmbarEstado
import com.duoc.aquaflow.ui.theme.AmbarTextoOscuro
import com.duoc.aquaflow.ui.theme.RojoSeleccionOscuro
import com.duoc.aquaflow.ui.theme.VerdeSeleccionOscuro
import com.duoc.aquaflow.ui.theme.AquaAzulAccion
import com.duoc.aquaflow.ui.theme.AquaFlowTheme
import com.duoc.aquaflow.ui.theme.AquaRojoEstado
import com.duoc.aquaflow.ui.theme.AquaTextoSecundario
import com.duoc.aquaflow.ui.theme.AquaVerde
import com.duoc.aquaflow.viewmodel.EncuestaSaludViewModel
import com.duoc.aquaflow.viewmodel.EncuestaSaludUiState
import com.duoc.aquaflow.ui.theme.colorTema

private val AzulAccion = AquaAzulAccion
private val GrisInactivo = Color(0xFFF0F3F7)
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
    centroCultivo: String = "Centro sin asignar",
    editandoResumen: Boolean = false,
    buzoReserva: FichaBuzo? = null,
    vmReserva: EncuestaSaludViewModel? = null
) {
    val ui by vm.ui.collectAsState()
    val uiReserva = vmReserva?.ui?.collectAsState()?.value
    val faltanRespuestas = PREGUNTAS_SALUD.any { ui.respuestas[it] == null } ||
        (buzoReserva != null && PREGUNTAS_SALUD.any { uiReserva?.respuestas?.get(it) == null })
    val error = errorExterno ?: ui.error?.let {
        if (buzoReserva == null) it else "Buzo técnico · $it"
    } ?: uiReserva?.error?.let { "Buzo de reserva · $it" }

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
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            PieAccionesFaena {
                if (faltanRespuestas) {
                    Text(
                        if (editandoResumen) "Responde las preguntas pendientes para guardar."
                        else "Responde las preguntas pendientes para continuar.",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                error?.let {
                    Text(
                        it,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                AccionFaena(
                    texto = if (editandoResumen) "Guardar cambios" else "Continuar a AST",
                    enabled = !ocupado && !faltanRespuestas,
                    onClick = {
                        val titular = vm.guardar()
                        val reserva = vmReserva?.guardar()
                        if (titular != null && (buzoReserva == null || reserva != null)) {
                            onGuardar(titular.copy(reserva = buzoReserva?.let { EncuestaReserva(it.id, requireNotNull(reserva)) }))
                        }
                    }
                )
                if (!editandoResumen) AccionBorradorFaena(
                    enabled = !ocupado,
                    onClick = {
                        val reserva = vmReserva?.borrador()
                        onGuardarBorrador(vm.borrador().copy(
                            reserva = buzoReserva?.let { buzo -> reserva?.let { EncuestaReserva(buzo.id, it) } }
                        ))
                    }
                )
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
            TarjetaEncuestaBuzo("Buzo técnico", buzo, ui, vm, expandidaInicial = true)
            if (buzoReserva != null && vmReserva != null && uiReserva != null) {
                TarjetaEncuestaBuzo("Buzo de reserva", buzoReserva.nombre, uiReserva, vmReserva)
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun ProgresoSalud() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp),
        shape = RoundedCornerShape(13.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(color = AzulAccion, shape = CircleShape) {
                    Text("3", color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
                }
                Text("FLUJO OPERATIVO DE FAENA", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text("Paso 3 de 5", style = MaterialTheme.typography.labelSmall, color = colorTema(GrisTexto, MaterialTheme.colorScheme.onSurfaceVariant))
            }
            androidx.compose.material3.LinearProgressIndicator(
                progress = { 0.6f }, modifier = Modifier.fillMaxWidth(),
                trackColor = colorTema(Color(0xFFE5EAF0), MaterialTheme.colorScheme.surfaceVariant)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("3. ENCUESTA SALUD", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colorTema(Color(0xFF334155), MaterialTheme.colorScheme.onSurface))
                Text("Sig: Formulario AST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TarjetaEncuestaBuzo(
    rol: String,
    nombre: String,
    ui: EncuestaSaludUiState,
    vm: EncuestaSaludViewModel,
    expandidaInicial: Boolean = false
) {
    val respondidas = PREGUNTAS_SALUD.count { ui.respuestas[it] != null }
    AquaSectionCard(
        title = rol,
        subtitle = "${nombre.ifBlank { "Sin asignar" }} · $respondidas de ${PREGUNTAS_SALUD.size} respuestas",
        icon = Icons.Default.Shield,
        collapsible = true,
        initiallyExpanded = expandidaInicial
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(Icons.Default.FavoriteBorder, contentDescription = null, tint = Color(0xFFEF476F), modifier = Modifier.size(18.dp))
            Text("PRESIÓN ARTERIAL", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colorTema(Color(0xFF334155), MaterialTheme.colorScheme.onSurface))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MedicionSaludCard(
                titulo = "SISTÓLICA", valor = ui.sistolica, unidad = "mmHg",
                rango = Reglas.RANGO_SISTOLICA, optimo = 90..119, normal = 120..139,
                modifier = Modifier.weight(1f),
                onCambiar = vm::cambiarSistolica
            )
            MedicionSaludCard(
                titulo = "DIASTÓLICA", valor = ui.diastolica, unidad = "mmHg",
                rango = Reglas.RANGO_DIASTOLICA, optimo = 60..79, normal = 80..89,
                modifier = Modifier.weight(1f),
                onCambiar = vm::cambiarDiastolica
            )
        }
        MedicionSaludCard(
            titulo = "SPO2", valor = ui.saturacion, unidad = "%",
            rango = Reglas.RANGO_SATURACION, optimo = 98..100, normal = 95..97,
            saturacion = true,
            onCambiar = vm::cambiarSaturacion
        )

        EncuestaPreventivaCard(ui.respuestas, respondidas, vm::responderPregunta)
        ResultadoSaludCard(
            nivel = ui.salud.takeIf { respondidas == PREGUNTAS_SALUD.size },
            alertas = ui.alertas.size,
            fueraDeRango = ui.sistolicaFuera || ui.diastolicaFuera || ui.saturacionFuera
        )
    }
}

private enum class EstadoMedicion(val etiqueta: String, val fondo: Color, val texto: Color) {
    PENDIENTE("PENDIENTE", GrisInactivo, GrisTexto),
    REVISAR("REVISAR", Color(0xFFFFEBEE), AquaRojoEstado),
    NORMAL("NORMAL", Color(0xFFE6F0FF), AzulAccion),
    OPTIMO("ÓPTIMO", Color(0xFFE4FFF4), Color(0xFF047857))
}

@Composable
private fun MedicionSaludCard(
    titulo: String,
    valor: String,
    unidad: String,
    rango: IntRange,
    optimo: IntRange,
    normal: IntRange,
    modifier: Modifier = Modifier.fillMaxWidth(),
    saturacion: Boolean = false,
    onCambiar: (String) -> Unit
) {
    val numero = valor.toIntOrNull() ?: 0
    // Indicadores visuales de la encuesta académica.
    val estado = when (numero) {
        0 -> EstadoMedicion.PENDIENTE
        in optimo -> EstadoMedicion.OPTIMO
        in normal -> EstadoMedicion.NORMAL
        else -> EstadoMedicion.REVISAR
    }
    val colores = MaterialTheme.colorScheme
    val (fondoOscuro, textoOscuro) = when (estado) {
        EstadoMedicion.PENDIENTE -> colores.surfaceVariant to colores.onSurfaceVariant
        EstadoMedicion.REVISAR -> colores.errorContainer to colores.onErrorContainer
        EstadoMedicion.NORMAL -> colores.primaryContainer to colores.onPrimaryContainer
        EstadoMedicion.OPTIMO -> colores.tertiaryContainer to colores.onTertiaryContainer
    }
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp),
        border = BorderStroke(1.dp, colores.outlineVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(titulo, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colores.onSurface)
                Surface(
                    color = colorTema(estado.fondo, fondoOscuro),
                    contentColor = colorTema(estado.texto, textoOscuro),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(estado.etiqueta, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center) {
                BasicTextField(
                    value = valor,
                    onValueChange = onCambiar,
                    modifier = Modifier.width(66.dp),
                    textStyle = TextStyle(
                        color = colorTema(Color(0xFF1E293B), MaterialTheme.colorScheme.onSurface),
                        fontSize = if (saturacion) 25.sp else 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Spacer(Modifier.width(5.dp))
                Text(unidad, modifier = Modifier.padding(bottom = 3.dp), style = MaterialTheme.typography.labelSmall, color = colores.onSurfaceVariant)
            }
            Text("${rango.first}-${rango.last} $unidad", modifier = Modifier.align(Alignment.CenterHorizontally), style = MaterialTheme.typography.labelSmall, color = colores.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonMedicion(Icons.Default.Remove, "Disminuir $titulo", Modifier.weight(1f), enabled = numero > rango.first) {
                    onCambiar((numero - 1).toString())
                }
                BotonMedicion(Icons.Default.Add, "Aumentar $titulo", Modifier.weight(1f), enabled = numero < rango.last) {
                    onCambiar((if (numero == 0) rango.first else numero + 1).toString())
                }
            }
        }
    }
}

@Composable
private fun BotonMedicion(icon: androidx.compose.ui.graphics.vector.ImageVector, descripcion: String, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = modifier.heightIn(min = 48.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        color = if (enabled) colorTema(Color(0xFFF1F5F9), MaterialTheme.colorScheme.surfaceVariant) else colorTema(Color(0xFFF7F8FA), MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, Color(0xFFE0E7EF))
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = descripcion, tint = if (enabled) colorTema(Color(0xFF334155), MaterialTheme.colorScheme.onSurface) else colorTema(Color(0xFFB8C0CC), MaterialTheme.colorScheme.outline), modifier = Modifier.size(17.dp))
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
                    RespuestaSalud("Sí", respuesta == true, true, Modifier.weight(1f).testTag("pregunta-$index-si")) {
                        onResponder(pregunta, true)
                    }
                    RespuestaSalud("No", respuesta == false, false, Modifier.weight(1f).testTag("pregunta-$index-no")) {
                        onResponder(pregunta, false)
                    }
                }
                if (respuesta == false) {
                    Text("Respuesta con alerta. Requiere revisión.", color = colorTema(AquaAmbarEstado, AmbarTextoOscuro), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun RespuestaSalud(texto: String, seleccionada: Boolean, afirmativa: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colorActivo = if (afirmativa) {
        colorTema(AquaVerde, VerdeSeleccionOscuro)
    } else {
        colorTema(AquaRojoEstado, RojoSeleccionOscuro)
    }
    Surface(
        modifier = modifier.heightIn(min = 48.dp).selectable(
            selected = seleccionada,
            onClick = onClick,
            role = Role.RadioButton
        ),
        color = if (seleccionada) colorActivo else colorTema(GrisInactivo, MaterialTheme.colorScheme.surfaceVariant),
        contentColor = if (seleccionada) Color.White else colorTema(Color(0xFF475569), MaterialTheme.colorScheme.onSurfaceVariant),
        shape = RoundedCornerShape(7.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (afirmativa) Icons.Default.CheckCircle else Icons.Default.Cancel,
                contentDescription = if (afirmativa) "Check positivo de Sí" else "X de No",
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(texto, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ResultadoSaludCard(nivel: NivelSalud?, alertas: Int, fueraDeRango: Boolean) {
    AquaSectionCard(title = "Resultado de la evaluación", icon = Icons.Default.FavoriteBorder, centered = true) {
        Column(
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SemaforoSalud(nivel, texto = nivel?.texto ?: "Evaluación pendiente")
            if (fueraDeRango) {
                Text("Revisa las mediciones marcadas.", color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            } else if (nivel == null) {
                Text("Completa los signos vitales y responde todas las preguntas.", textAlign = TextAlign.Center)
            }
            if (alertas > 0) {
                Text(
                    if (alertas == 1) "1 respuesta con alerta" else "$alertas respuestas con alerta",
                    color = colorTema(AquaAmbarEstado, AmbarTextoOscuro),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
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
