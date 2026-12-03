package com.duoc.aquaflow.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.duoc.aquaflow.model.ChecklistFaena
import com.duoc.aquaflow.model.FichaBuzo
import com.duoc.aquaflow.model.MetadatosFoto
import com.duoc.aquaflow.model.fotosAsociadasPorEquipo
import com.duoc.aquaflow.model.fotosDelBuzoReserva
import java.text.DateFormat
import java.util.Date

@Composable
fun EvidenciasGaleria(
    checklist: ChecklistFaena,
    buzoTitular: String,
    buzoReserva: FichaBuzo?,
    onQuitar: ((String) -> Unit)? = null
) {
    val titular = checklist.fotosAsociadasPorEquipo()
    val reserva = checklist.fotosDelBuzoReserva(buzoReserva?.id)
    var equipoAbierto by rememberSaveable(checklist.idFaena) { mutableStateOf<String?>(null) }
    var fotoAmpliada by rememberSaveable(checklist.idFaena) { mutableStateOf<String?>(null) }
    val etiquetaTitular = buzoTitular.takeIf(String::isNotBlank)?.let { "Buzo técnico · $it" } ?: "Buzo técnico"
    val etiquetaReserva = buzoReserva?.let { "Buzo de reserva · ${it.nombre}" }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        checklist.items.forEach { equipo ->
            val capturas = buildList {
                add(etiquetaTitular to titular[equipo.id])
                if (etiquetaReserva != null) add(etiquetaReserva to reserva[equipo.id])
            }
            if (capturas.none { it.second != null }) return@forEach
            AquaSectionCard(title = equipo.titulo, subtitle = equipo.categoria.ifBlank { null }) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    capturas.forEach { (rol, ruta) ->
                        MiniaturaEvidencia(rol, ruta, Modifier.weight(1f)) { equipoAbierto = equipo.id }
                    }
                }
                TextButton(onClick = { equipoAbierto = equipo.id }) { Text("Ver evidencias") }
            }
            if (equipoAbierto == equipo.id && fotoAmpliada == null) {
                Dialog(onDismissRequest = { equipoAbierto = null }) {
                    val colores = MaterialTheme.colorScheme
                    Surface(
                        modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = colores.surface
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Evidencia fotográfica", style = MaterialTheme.typography.labelLarge, color = colores.primary)
                                    Text(equipo.titulo, style = MaterialTheme.typography.titleLarge)
                                }
                                IconButton(onClick = { equipoAbierto = null }) {
                                    Icon(Icons.Default.Close, contentDescription = "Cerrar evidencias", tint = colores.onSurfaceVariant)
                                }
                            }
                            HorizontalDivider(color = colores.outlineVariant)
                            Column(
                                modifier = Modifier.weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState()).padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                capturas.forEach { (rol, ruta) ->
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = colores.secondaryContainer,
                                        border = BorderStroke(1.dp, colores.outlineVariant)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            MiniaturaEvidencia(
                                                rol, ruta, Modifier.fillMaxWidth(),
                                                alto = if (ruta == null) 56.dp else 120.dp
                                            ) { fotoAmpliada = ruta }
                                            DetalleCaptura(ruta?.let(checklist.metadatosPorFoto::get))
                                            if (ruta != null && onQuitar != null) {
                                                TextButton(
                                                    modifier = Modifier.align(Alignment.End),
                                                    colors = ButtonDefaults.textButtonColors(contentColor = colores.error),
                                                    onClick = {
                                                        onQuitar(ruta)
                                                        if (capturas.count { it.second != null } == 1) equipoAbierto = null
                                                    }
                                                ) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Quitar foto")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (equipoAbierto == equipo.id) {
                capturas.firstOrNull { it.second != null && it.second == fotoAmpliada }?.let { (rol, ruta) ->
                    VisorEvidencia("${equipo.titulo} · $rol", requireNotNull(ruta)) { fotoAmpliada = null }
                }
            }
        }
    }
}

@Composable
private fun MiniaturaEvidencia(
    etiqueta: String,
    ruta: String?,
    modifier: Modifier,
    alto: Dp = 92.dp,
    onVer: () -> Unit
) {
    val foto = cargarFotoEvidencia(ruta)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.labelLarge)
        Surface(
            onClick = onVer,
            enabled = ruta != null,
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Box(Modifier.fillMaxWidth().height(alto), contentAlignment = Alignment.Center) {
                val bitmap = foto.bitmap
                if (bitmap != null) {
                    Image(bitmap.asImageBitmap(), "Foto de $etiqueta", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Text(
                        when {
                            ruta == null -> "Pendiente"
                            foto.cargando -> "Cargando…"
                            else -> "Imagen no disponible"
                        },
                        Modifier.padding(8.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun DetalleCaptura(foto: MetadatosFoto?) {
    val fecha = foto?.capturadaEn?.let { DateFormat.getDateTimeInstance().format(Date(it)) }
    val detalle = listOfNotNull(fecha, foto?.capturadaPor?.takeIf(String::isNotBlank))
    if (detalle.isNotEmpty()) Text(
        detalle.joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
