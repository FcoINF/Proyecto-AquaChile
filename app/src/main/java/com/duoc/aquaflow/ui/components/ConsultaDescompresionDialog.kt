package com.duoc.aquaflow.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.duoc.aquaflow.model.FamiliaTablas
import com.duoc.aquaflow.model.InmersionAnterior
import java.text.DateFormat
import java.util.Date

private const val TABLAS_DIRECTEMAR =
    "https://www.directemar.cl/directemar/site/docs/20210827/20210827121836/8330_1_160821_directemar.pdf"

@Composable
internal fun ConsultaDescompresionDialog(
    familia: FamiliaTablas?,
    buzo: String,
    anterior: InmersionAnterior?,
    estadoHistorial: String,
    consultando: Boolean,
    onCambiarFamilia: (FamiliaTablas) -> Unit,
    onActualizarHistorial: (() -> Unit)?,
    onCerrar: () -> Unit
) {
    var elegirFamilia by remember { mutableStateOf(false) }
    var errorEnlace by remember(familia) { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Tabla de descompresión") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Familia configurada", style = MaterialTheme.typography.titleSmall)
                Box {
                    OutlinedButton(onClick = { elegirFamilia = true }) {
                        Text(familia?.titulo ?: "Elegir familia")
                    }
                    DropdownMenu(expanded = elegirFamilia, onDismissRequest = { elegirFamilia = false }) {
                        FamiliaTablas.entries.forEach { opcion ->
                            DropdownMenuItem(
                                text = { Text(opcion.titulo) },
                                onClick = {
                                    onCambiarFamilia(opcion)
                                    elegirFamilia = false
                                }
                            )
                        }
                    }
                }
                TextButton(
                    enabled = familia != null,
                    onClick = {
                        familia?.let {
                            errorEnlace = runCatching { uriHandler.openUri("$TABLAS_DIRECTEMAR#page=${it.pagina}") }.isFailure
                        }
                    }
                ) { Text("Abrir tabla oficial de DIRECTEMAR") }
                if (errorEnlace) {
                    Text("No se pudo abrir el enlace oficial.", color = MaterialTheme.colorScheme.error)
                }

                Text("Último cierre del buzo", style = MaterialTheme.typography.titleSmall)
                Text(buzo)
                if (anterior != null) {
                    val fecha = anterior.cierreRegistradoEn.takeIf { it > 0 }?.let {
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
                    }
                    Text("${anterior.centro} · ${anterior.faenaId.take(8).uppercase()}")
                    Text(fecha ?: "Fecha de cierre sin registrar")
                    anterior.mediciones?.let {
                        Text("${it.profundidadMaximaMetros} m · ${it.tiempoFondoMinutos} min de fondo")
                    } ?: Text("Mediciones sin registrar.")
                    Text(
                        "Para una inmersión sucesiva, verifica la hora real de salida en la bitácora.",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else if (!consultando) {
                    Text("El historial disponible no contiene cierres previos para este buzo.")
                }
                Text(estadoHistorial, style = MaterialTheme.typography.bodySmall)
                if (onActualizarHistorial != null) {
                    TextButton(onClick = onActualizarHistorial, enabled = !consultando) { Text("Actualizar historial") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onCerrar) { Text("Cerrar") } }
    )
}
