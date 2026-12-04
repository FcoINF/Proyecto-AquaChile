package com.duoc.aquaflow.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duoc.aquaflow.model.EstadoEquipo
import com.duoc.aquaflow.model.ItemEquipamiento
import com.duoc.aquaflow.ui.theme.AmbarSeleccionOscuro
import com.duoc.aquaflow.ui.theme.RojoSeleccionOscuro
import com.duoc.aquaflow.ui.theme.VerdeSeleccionOscuro
import com.duoc.aquaflow.ui.theme.colorTema

@Composable
fun ItemChecklist(
    item: ItemEquipamiento,
    fotoCapturada: Boolean = false,
    onEstadoCambiado: (EstadoEquipo) -> Unit,
    onTomarFoto: (() -> Unit)? = null,
    mostrarEstados: Boolean = true,
    buzoTitular: String = "",
    buzoReserva: String? = null,
    fotoReservaCapturada: Boolean = false,
    onTomarFotoReserva: (() -> Unit)? = null
) {
    val categoriaTexto = item.categoria.ifBlank {
        when (item.id) {
            "1" -> "EQUIPO 01 • SUMINISTRO PRIMARIO"
            "2" -> "EQUIPO 02 • PERSONAL"
            "3" -> "EQUIPO 03 • RESPALDO RESCATE"
            else -> "EQUIPO 0${item.id} • DISTRIBUCIÓN Y LÍNEA"
        }
    }

    val badgeTexto = item.badge.ifBlank {
        when (item.id) {
            "1" -> "220 BAR"
            "2" -> "BUZO #1"
            "3" -> "210 BAR"
            else -> "SISTEMA OK"
        }
    }

    val iconVector: ImageVector = when {
        item.id == "1" || item.titulo.contains("Compresor", ignoreCase = true) -> Icons.Default.Air
        item.id == "2" || item.titulo.contains("Traje", ignoreCase = true) -> Icons.AutoMirrored.Filled.DirectionsRun
        item.id == "3" || item.titulo.contains("Botellón", ignoreCase = true) || item.titulo.contains("Rescate", ignoreCase = true) -> Icons.Default.Shield
        else -> Icons.Default.Build
    }
    val estadoColor = when (item.estado) {
        EstadoEquipo.CUMPLE -> Color(0xFF059669)
        EstadoEquipo.NO_CUMPLE -> Color(0xFFDC2626)
        EstadoEquipo.OBSERVADO -> Color(0xFFF59E0B)
        EstadoEquipo.PENDIENTE -> colorTema(Color(0xFFD1D5DB), MaterialTheme.colorScheme.outlineVariant)
    }
    val fondoTarjeta = colorTema(Color(0xFFF3F4F6), MaterialTheme.colorScheme.surface)
    val fondoEtiqueta = colorTema(Color(0xFFE5E7EB), MaterialTheme.colorScheme.surfaceVariant)
    val textoSecundario = colorTema(Color(0xFF475569), MaterialTheme.colorScheme.onSurfaceVariant)

    Card(
        modifier = Modifier
            .testTag("equipo-${item.id}")
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = fondoTarjeta),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, estadoColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp)
        ) {
            // Header Row: Icon | Category + Title + Description | Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Icon Box
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            fondoEtiqueta,
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = textoSecundario,
                        modifier = Modifier.size(19.dp)
                    )
                }

                // Middle Text Info
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp, end = 5.dp)
                ) {
                    Text(
                        text = categoriaTexto,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp,
                            color = textoSecundario
                        )
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = item.titulo,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = colorTema(Color(0xFF0F172A), MaterialTheme.colorScheme.onSurface)
                        )
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    if (item.descripcion.isNotBlank()) {
                        Text(
                            text = item.descripcion,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = colorTema(Color(0xFF64748B), MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        )
                    }
                }

                // Right Badge
                if (badgeTexto.isNotBlank() && item.id != "4") {
                    Box(
                        modifier = Modifier
                            .background(
                                fondoEtiqueta,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = badgeTexto,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = textoSecundario
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (mostrarEstados) Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(fondoEtiqueta, shape = RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EstadoSegmentedButton(
                        texto = "Cumple",
                        seleccionado = item.estado == EstadoEquipo.CUMPLE,
                        colorActivo = colorTema(Color(0xFF059669), VerdeSeleccionOscuro),
                        icon = Icons.Default.CheckCircle,
                        modifier = Modifier.weight(1f)
                    ) { onEstadoCambiado(EstadoEquipo.CUMPLE) }

                    EstadoSegmentedButton(
                        texto = "No Cumple",
                        seleccionado = item.estado == EstadoEquipo.NO_CUMPLE,
                        colorActivo = colorTema(Color(0xFFDC2626), RojoSeleccionOscuro),
                        icon = Icons.Default.Cancel,
                        modifier = Modifier.weight(1f)
                    ) { onEstadoCambiado(EstadoEquipo.NO_CUMPLE) }

                    EstadoSegmentedButton(
                        texto = "Observado",
                        seleccionado = item.estado == EstadoEquipo.OBSERVADO,
                        colorActivo = colorTema(Color(0xFFD97706), AmbarSeleccionOscuro),
                        icon = Icons.Default.Warning,
                        modifier = Modifier.weight(1f)
                    ) { onEstadoCambiado(EstadoEquipo.OBSERVADO) }
                }
            }

            if (onTomarFoto != null) {
                BotonEvidenciaEquipo(
                    buzoTitular, fotoCapturada, onTomarFoto,
                    buzoReserva, fotoReservaCapturada, onTomarFotoReserva
                )
            }
        }
    }
}

@Composable
private fun BotonEvidenciaEquipo(
    titular: String,
    fotoTitular: Boolean,
    onFotoTitular: () -> Unit,
    reserva: String?,
    fotoReserva: Boolean,
    onFotoReserva: (() -> Unit)?
) {
    val total = if (reserva == null) 1 else 2
    val capturadas = (if (fotoTitular) 1 else 0) + (if (reserva != null && fotoReserva) 1 else 0)
    val completas = capturadas == total
    val color = when {
        completas -> colorTema(Color(0xFF047857), MaterialTheme.colorScheme.tertiary)
        capturadas == 0 -> colorTema(Color(0xFFB91C1C), MaterialTheme.colorScheme.error)
        else -> colorTema(Color(0xFF92400E), Color(0xFFFFD49B))
    }
    val etiquetaTitular = titular.takeIf(String::isNotBlank)?.let { "Buzo técnico · $it" } ?: "Buzo técnico"
    val etiquetaReserva = reserva?.let { "Buzo de reserva · $it" }
    var elegir by rememberSaveable { mutableStateOf(false) }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = {
            when {
                !fotoTitular || reserva == null -> onFotoTitular()
                !fotoReserva -> onFotoReserva?.invoke()
                else -> elegir = true
            }
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, color),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(if (completas) Icons.Default.CheckCircle else Icons.Default.PhotoCamera, contentDescription = null)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (completas) "Volver a tomar foto" else "Tomar foto",
                style = MaterialTheme.typography.labelLarge
            )
            if (!completas) {
                Text(
                    if (fotoTitular) etiquetaReserva.orEmpty() else etiquetaTitular,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text("$capturadas de $total", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
    if (elegir && etiquetaReserva != null && onFotoReserva != null) {
        AlertDialog(
            onDismissRequest = { elegir = false },
            title = { Text("¿Qué foto quieres volver a tomar?") },
            text = {
                Column {
                    TextButton(onClick = { elegir = false; onFotoTitular() }) { Text(etiquetaTitular) }
                    TextButton(onClick = { elegir = false; onFotoReserva() }) { Text(etiquetaReserva) }
                }
            },
            confirmButton = { TextButton(onClick = { elegir = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun EstadoSegmentedButton(
    texto: String,
    seleccionado: Boolean,
    colorActivo: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (seleccionado) colorActivo else Color.Transparent,
        contentColor = if (seleccionado) Color.White else colorTema(Color(0xFF334155), MaterialTheme.colorScheme.onSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (seleccionado) Color.White else colorTema(Color(0xFF475569), MaterialTheme.colorScheme.onSurfaceVariant)
            )
            Text(
                text = texto,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun EstadoButton(
    texto: String,
    seleccionado: Boolean,
    colorActivo: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val icon = when (texto) {
        "Cumple" -> Icons.Default.CheckCircle
        "No Cumple" -> Icons.Default.Cancel
        else -> Icons.Default.Warning
    }
    EstadoSegmentedButton(
        texto = texto,
        seleccionado = seleccionado,
        colorActivo = colorActivo,
        icon = icon,
        modifier = modifier,
        onClick = onClick
    )
}
