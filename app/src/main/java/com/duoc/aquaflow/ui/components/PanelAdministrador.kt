package com.duoc.aquaflow.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duoc.aquaflow.domain.GrupoFaena
import com.duoc.aquaflow.domain.ReglasDecision
import com.duoc.aquaflow.domain.ReglasPanel
import com.duoc.aquaflow.domain.ReglasSecciones
import com.duoc.aquaflow.model.FaenaGuardada
import com.duoc.aquaflow.model.ResultadoFaena
import com.duoc.aquaflow.ui.theme.coloresBotonPrincipal
import com.duoc.aquaflow.ui.theme.AquaAmbarEstado
import com.duoc.aquaflow.ui.theme.AquaAzul
import com.duoc.aquaflow.ui.theme.AquaAzulAccion
import com.duoc.aquaflow.ui.theme.AquaRojoEstado
import com.duoc.aquaflow.ui.theme.AquaVerdeEstado
import com.duoc.aquaflow.ui.theme.colorTema
import com.duoc.aquaflow.ui.theme.AquaGrisSuave
import com.duoc.aquaflow.ui.theme.AquaAzulAccionSuave

private val AzulJefatura = AquaAzulAccion
private val AzulNocheJefatura: Color
    @Composable get() = colorTema(AquaAzul, MaterialTheme.colorScheme.surfaceContainerHigh)
private val TextoJefatura: Color
    @Composable get() = colorTema(AquaAzul, MaterialTheme.colorScheme.onSurface)

@Composable
fun PanelAdministrador(faenas: List<FaenaGuardada>, onVerFaena: (String) -> Unit) {
    val grupos = ReglasPanel.agrupar(faenas)
    var seleccionado by rememberSaveable { mutableStateOf(GrupoFaena.ABIERTAS) }
    val seccion = when (seleccionado) {
        GrupoFaena.ABIERTAS -> "Pendientes de decisión"
        GrupoFaena.EN_PROCESO -> "Faenas Autorizadas"
        GrupoFaena.RECHAZADAS -> "Faenas Rechazadas"
        GrupoFaena.CERRADAS -> "Faenas Cerradas"
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Estado de las faenas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextoJefatura)
        Text("Selecciona una tarjeta para consultar y auditar sus faenas en terreno.", style = MaterialTheme.typography.bodyMedium, color = colorTema(AquaAzulAccion, MaterialTheme.colorScheme.onSurfaceVariant))

        val filas = listOf(listOf(GrupoFaena.ABIERTAS)) + GrupoFaena.entries.drop(1).chunked(2)
        filas.forEach { fila ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
            ) {
                fila.forEach { grupo ->
                    val elegido = seleccionado == grupo
                    val contador = grupos.getValue(grupo).size
                    TarjetaResumenGrupo(
                        grupo = grupo,
                        contador = contador,
                        elegido = elegido,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = { seleccionado = grupo }
                    )
                }
            }
        }

        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(seccion, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextoJefatura)
            Text(
                when (seleccionado) {
                    GrupoFaena.ABIERTAS -> "Revisa los expedientes pendientes y sus bloqueos operativos."
                    GrupoFaena.EN_PROCESO -> "Faenas autorizadas que están en agua o en proceso."
                    GrupoFaena.RECHAZADAS -> "Faenas rechazadas por condiciones o controles operativos."
                    GrupoFaena.CERRADAS -> "Bitácora histórica de faenas finalizadas."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colorTema(AquaAzulAccion, MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }

        val visibles = grupos.getValue(seleccionado)
        if (visibles.isEmpty()) {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp)) {
                Text("No hay faenas en esta categoría.", Modifier.fillMaxWidth().padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            visibles.forEach { faena ->
                TarjetaFaenaJefatura(faena, seleccionado, onVerFaena)
            }
        }
    }
}

@Composable
private fun TarjetaResumenGrupo(
    grupo: GrupoFaena,
    contador: Int,
    elegido: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorFondo = if (elegido) AzulNocheJefatura else MaterialTheme.colorScheme.surface
    val colorTexto = if (elegido) Color.White else TextoJefatura
    val estilo = when (grupo) {
        GrupoFaena.ABIERTAS -> EstiloGrupo(
            "Por decidir", "Expedientes por revisar", "DECISIÓN", Icons.Default.PendingActions,
            Color(0xFF1D4ED8), Color(0xFFE8F0FF)
        )
        GrupoFaena.EN_PROCESO -> EstiloGrupo(
            "Autorizadas", "En agua / En proceso", "ACTIVAS", Icons.Default.Waves,
            Color(0xFF00674F), Color(0xFFDDF6EC)
        )
        GrupoFaena.RECHAZADAS -> EstiloGrupo(
            "Rechazadas", "Clima o equipos", "OBSERVADAS", Icons.Default.Cancel,
            Color(0xFFAE2436), Color(0xFFFDE8EA)
        )
        GrupoFaena.CERRADAS -> EstiloGrupo(
            "Cerradas", "Bitácora histórica", "HISTÓRICO", Icons.Default.Archive,
            Color(0xFF3E5875), Color(0xFFE9EFF8)
        )
    }
    val subColor = if (elegido) Color(0xFFD8E2EF) else colorTema(AquaAzulAccion, MaterialTheme.colorScheme.onSurfaceVariant)

    Card(
        modifier = modifier.semantics { selected = elegido }.clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        colors = CardDefaults.cardColors(containerColor = colorFondo),
        elevation = CardDefaults.cardElevation(if (elegido) 1.dp else 0.dp),
        border = if (!elegido) BorderStroke(1.dp, colorTema(AquaAzulAccionSuave, MaterialTheme.colorScheme.outlineVariant)) else null
    ) {
        Column(
            Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    contador.toString(),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorTexto
                )
                Icon(
                    estilo.icono,
                    contentDescription = null,
                    tint = if (elegido) estilo.fondoEtiqueta else estilo.acento,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(estilo.titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colorTexto)
            Text(estilo.descripcion, style = MaterialTheme.typography.labelSmall, color = subColor)
            Spacer(Modifier.weight(1f))
            Surface(color = estilo.fondoEtiqueta, shape = RoundedCornerShape(4.dp)) {
                Text(
                    estilo.etiqueta,
                    Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    color = estilo.acento,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private data class EstiloGrupo(
    val titulo: String,
    val descripcion: String,
    val etiqueta: String,
    val icono: ImageVector,
    val acento: Color,
    val fondoEtiqueta: Color
)

@Composable
private fun TarjetaFaenaJefatura(faena: FaenaGuardada, grupo: GrupoFaena, onVerFaena: (String) -> Unit) {
    val apertura = faena.resumen.apertura
    val resultado = ReglasDecision.evaluar(faena.resumen).resultado
    val colorBorde = when {
        grupo == GrupoFaena.RECHAZADAS || resultado == ResultadoFaena.REQUIERE_REVISION -> AquaRojoEstado
        resultado == ResultadoFaena.OBSERVADO -> AquaAmbarEstado
        grupo == GrupoFaena.EN_PROCESO || grupo == GrupoFaena.CERRADAS -> AquaVerdeEstado
        else -> AquaAzulAccion
    }
    val progreso = ReglasSecciones.estados(faena.resumen).values.count { it == com.duoc.aquaflow.model.EstadoSeccion.COMPLETA }
    val salud = faena.resumen.encuesta
    val nombreTarea = faena.resumen.ast?.tipologia?.takeIf(String::isNotBlank) ?: "Operación de buceo"
    val centro = apertura.centroCultivo.ifBlank { "Centro sin asignar" }
    val codigo = apertura.id.takeLast(9).uppercase()
    val fotos = faena.resumen.checklist?.fotosEvidencia?.size ?: 0
    val mediciones = faena.cierre?.mediciones

    Card(
        modifier = Modifier.fillMaxWidth().drawWithContent {
            drawContent()
            val inset = 10.dp.toPx()
            val ancho = 4.dp.toPx()
            drawRect(
                color = colorBorde,
                topLeft = androidx.compose.ui.geometry.Offset(0f, inset),
                size = androidx.compose.ui.geometry.Size(ancho, (size.height - inset * 2).coerceAtLeast(0f))
            )
        },
        shape = RoundedCornerShape(11.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, colorBorde.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 13.dp, end = 10.dp, top = 10.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = AzulNocheJefatura, shape = RoundedCornerShape(4.dp)) {
                            Text("FAENA #$codigo", Modifier.padding(horizontal = 5.dp, vertical = 3.dp), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(color = colorBorde.copy(alpha = 0.12f), shape = RoundedCornerShape(5.dp)) {
                        Text("● Paso $progreso/5", Modifier.padding(horizontal = 5.dp, vertical = 4.dp), color = colorBorde, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(centro, style = MaterialTheme.typography.bodyMedium, color = TextoJefatura)
                Text(nombreTarea, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextoJefatura)

                Surface(color = colorTema(AquaGrisSuave, MaterialTheme.colorScheme.primaryContainer), shape = RoundedCornerShape(6.dp)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("BUZO ESPECIALISTA", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorTema(AquaAzulAccion, MaterialTheme.colorScheme.onSurfaceVariant))
                                Text(apertura.buzoAsignado.ifBlank { "Buzo por asignar" }, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextoJefatura)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("SUPERVISOR DE BUCEO", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorTema(AquaAzulAccion, MaterialTheme.colorScheme.onSurfaceVariant))
                                Text(apertura.supervisorACargo.ifBlank { "Supervisor por asignar" }, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextoJefatura)
                            }
                        }
                        salud?.let {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.FavoriteBorder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Text("SpO₂ ${it.saturacion}% • PA ${it.sistolica}/${it.diastolica}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    ValorOperativo("Prof. Máx.", mediciones?.let { "${it.profundidadMaximaMetros} m" } ?: "—", Modifier.weight(1f))
                    ValorOperativo("Tiempo Fondo", mediciones?.let { "${it.tiempoFondoMinutos} min" } ?: "—", Modifier.weight(1f))
                    ValorOperativo("DPR-24", if (progreso == 5) "100%" else "$progreso/5", Modifier.weight(1f))
                }
                mediciones?.alertas.orEmpty().forEach { alerta ->
                    Text(alerta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                if (fotos > 0 || resultado == ResultadoFaena.OBSERVADO) {
                    Surface(color = colorTema(AquaAzulAccionSuave, MaterialTheme.colorScheme.primaryContainer), shape = RoundedCornerShape(6.dp)) {
                        Row(Modifier.fillMaxWidth().padding(7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Default.Checklist, contentDescription = null, tint = AzulJefatura, modifier = Modifier.size(15.dp))
                            Text(
                                buildString {
                                    if (fotos > 0) append("$fotos fotos de pre-chequeo adjuntas")
                                    if (fotos > 0 && resultado == ResultadoFaena.OBSERVADO) append(" • ")
                                    if (resultado == ResultadoFaena.OBSERVADO) append("Presenta observaciones para revisión")
                                },
                                fontSize = 12.sp,
                                color = TextoJefatura
                            )
                        }
                    }
                }

                if (grupo == GrupoFaena.ABIERTAS) {
                    Button(
                        onClick = { onVerFaena(apertura.id) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(7.dp),
                        colors = coloresBotonPrincipal()
                    ) {
                        Text("Revisar y Visar", fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onVerFaena(apertura.id) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(0.dp, Color.Transparent),
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = colorTema(AquaAzulAccionSuave, MaterialTheme.colorScheme.primaryContainer), contentColor = TextoJefatura)
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("Revisar Detalle de Operación", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
        }
    }
}

@Composable
private fun ValorOperativo(titulo: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(titulo.uppercase(), fontSize = 12.sp, color = colorTema(AquaAzulAccion, MaterialTheme.colorScheme.onSurfaceVariant), fontWeight = FontWeight.Bold, maxLines = 1)
        Text(valor, fontSize = 12.sp, color = TextoJefatura, fontWeight = FontWeight.Bold)
    }
}
