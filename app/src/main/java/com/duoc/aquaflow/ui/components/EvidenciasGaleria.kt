package com.duoc.aquaflow.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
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
                AlertDialog(
                    onDismissRequest = { equipoAbierto = null },
                    title = { Text(equipo.titulo) },
                    text = {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            capturas.forEach { (rol, ruta) ->
                                Column(Modifier.weight(1f)) {
                                    MiniaturaEvidencia(rol, ruta, Modifier.fillMaxWidth()) { fotoAmpliada = ruta }
                                    DetalleCaptura(ruta?.let(checklist.metadatosPorFoto::get))
                                    if (ruta != null && onQuitar != null) {
                                        TextButton(onClick = {
                                            onQuitar(ruta)
                                            if (capturas.count { it.second != null } == 1) equipoAbierto = null
                                        }) { Text("Quitar foto") }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { equipoAbierto = null }) { Text("Cerrar") } }
                )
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
private fun MiniaturaEvidencia(etiqueta: String, ruta: String?, modifier: Modifier, onVer: () -> Unit) {
    val foto = cargarFotoEvidencia(ruta)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium)
        Surface(
            onClick = onVer,
            enabled = ruta != null,
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Box(Modifier.fillMaxWidth().height(92.dp), contentAlignment = Alignment.Center) {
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
    if (detalle.isNotEmpty()) Text(detalle.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
}
