package com.duoc.aquaflow.ui.screens.historial

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.*
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.duoc.aquaflow.data.repository.ResultadoMeteorologia
import com.duoc.aquaflow.domain.Reglas
import com.duoc.aquaflow.domain.ReglasCierre
import com.duoc.aquaflow.domain.ReglasDecision
import com.duoc.aquaflow.domain.ReglasSecciones
import com.duoc.aquaflow.model.*
import com.duoc.aquaflow.ui.components.AccionFaena
import com.duoc.aquaflow.ui.components.AlertasMeteorologicas
import com.duoc.aquaflow.ui.components.AquaSectionCard
import com.duoc.aquaflow.ui.components.BarraFaena
import com.duoc.aquaflow.ui.components.CierreFaenaFormulario
import com.duoc.aquaflow.ui.components.DatosMediciones
import com.duoc.aquaflow.ui.components.DatosMeteorologiaMaritima
import com.duoc.aquaflow.ui.components.EvidenciasGaleria
import com.duoc.aquaflow.ui.components.Guardando
import com.duoc.aquaflow.ui.components.ListadoTareas
import com.duoc.aquaflow.ui.components.SemaforoAst
import com.duoc.aquaflow.ui.components.SemaforoFaena
import com.duoc.aquaflow.ui.components.SemaforoSalud
import com.duoc.aquaflow.ui.theme.AquaAzul
import com.duoc.aquaflow.ui.theme.AquaAzulAccion
import com.duoc.aquaflow.ui.theme.AquaVerde
import com.duoc.aquaflow.ui.theme.SemaforoAmarillo
import com.duoc.aquaflow.util.FaenaPdfGenerator
import com.duoc.aquaflow.viewmodel.MeteorologiaUi
import com.duoc.aquaflow.viewmodel.ResumenFaenaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.duoc.aquaflow.ui.theme.colorTema

/**
 * Detalle de una faena guardada, pensado para la consulta desde el historial.
 *
 * Mantiene las acciones existentes (decidir, cerrar) pero presenta la información
 * como un expediente operativo: cabecera, métricas, chequeo médico, condiciones,
 * checklist, AST, decisión y cierre.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleFaenaScreen(
    vm: ResumenFaenaViewModel,
    faena: FaenaGuardada,
    rol: Rol,
    nombreUsuario: String,
    onDecidir: (RegistroDecision) -> Unit,
    onVolver: () -> Unit,
    onFinalizar: () -> Unit,
    onCerrar: ((RegistroCierre) -> Unit)? = null,
    onIniciar: (() -> Unit)? = null,
    ocupado: Boolean = false,
    errorExterno: String? = null,
    onPublicarCierre: (() -> Unit)? = null,
    cierrePublicado: Boolean = false,
    onAuditarAutorizacion: ((String) -> Unit)? = null,
    expedienteRemoto: com.duoc.aquaflow.data.remote.DetalleRemoto? = null,
    onActualizar: (() -> Unit)? = null,
    onRetirar: (() -> Unit)? = null,
    onRevisarAlerta: ((String) -> Unit)? = null,
    onEditarExpediente: (() -> Unit)? = null,
    envio: com.duoc.aquaflow.data.local.EnvioFaena? = null,
    climaActual: MeteorologiaUi = MeteorologiaUi(),
    onConsultarClima: (() -> Unit)? = null,
    consultaDescompresion: (@Composable (() -> Unit) -> Unit)? = null,
    familiaTablas: FamiliaTablas? = null
) {
    val ui by vm.ui.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val resumen = faena.resumen
    val apertura = resumen.apertura
    val decision = faena.decision
    val resultado = ReglasDecision.resultado(resumen)
    val faltantes = ReglasDecision.faltantes(resumen, exigirRiesgos = decision == null)
    val estados = ReglasSecciones.estados(resumen, exigirRiesgos = decision == null)
    var confirmarRetiro by androidx.compose.runtime.saveable.rememberSaveable(apertura.id) {
        androidx.compose.runtime.mutableStateOf(false)
    }
    if (confirmarRetiro) {
        AlertDialog(onDismissRequest = { confirmarRetiro = false }, title = { Text("Retirar expediente") },
            text = { Text("Se quitarán el prechequeo enviado y sus fotos del servidor.") },
            confirmButton = { TextButton(onClick = {
                confirmarRetiro = false
                onRetirar?.invoke()
            }) { Text("Retirar") } },
            dismissButton = { TextButton(onClick = { confirmarRetiro = false }) { Text("Cancelar") } })
    }

    Guardando(ocupado)

    Scaffold(
        topBar = {
            BarraFaena(
                titulo = "Detalle de faena",
                onVolver = onVolver,
                habilitada = !ocupado
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { CabeceraFaena(faena, expedienteRemoto) }
            item {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            try {
                                val uri = withContext(Dispatchers.IO) {
                                    FaenaPdfGenerator.generar(context, faena)
                                }
                                Toast.makeText(
                                    context,
                                    "Informe descargado en Descargas.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "application/pdf")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (_: ActivityNotFoundException) {
                                    Toast.makeText(
                                        context,
                                        "El informe está en Descargas, pero no hay un visor de PDF instalado.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            } catch (error: IOException) {
                                Toast.makeText(
                                    context,
                                    error.message ?: "No se pudo generar el informe PDF.",
                                    Toast.LENGTH_LONG
                                ).show()
                            } catch (error: SecurityException) {
                                Toast.makeText(
                                    context,
                                    error.message ?: "No se pudo guardar el informe en Descargas.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !ocupado
                ) {
                    Text("Descargar informe PDF")
                }
            }

            if (faltantes.isNotEmpty()) {
                item {
                    Aviso(
                        texto = "Expediente incompleto · Falta: ${faltantes.joinToString()}.",
                        fondo = MaterialTheme.colorScheme.errorContainer,
                        contenido = MaterialTheme.colorScheme.onErrorContainer,
                        icono = Icons.Filled.Info
                    )
                }
            }

            if (!errorExterno.isNullOrBlank()) {
                item {
                    Aviso(
                        texto = errorExterno,
                        fondo = MaterialTheme.colorScheme.errorContainer,
                        contenido = MaterialTheme.colorScheme.onErrorContainer,
                        icono = Icons.Filled.Warning
                    )
                }
            }

            item { FilaMetricas(faena) }
            item(key = "meteorologia") {
                SeccionDetalle(
                    titulo = "Meteorología marítima",
                    subtitulo = if (apertura.condicionesListas) "Open-Meteo · Terreno verificado" else "Open-Meteo · Verificación pendiente",
                    icono = Icons.Filled.Waves,
                    plegable = true
                ) {
                    val guardada = apertura.meteorologia
                    val resultado = climaActual.resultado
                    val clima = guardada ?: (resultado as? ResultadoMeteorologia.Disponible)?.condiciones
                    if (guardada == null) {
                        Text("Esta apertura no tiene una consulta meteorológica guardada.")
                        if (climaActual.cargando) Text("Consultando condiciones marítimas…")
                        if (resultado is ResultadoMeteorologia.Error) Text(resultado.mensaje)
                        if (resultado == ResultadoMeteorologia.SinConexion) Text("Sin conexión para consultar Open-Meteo.")
                        if (clima != null) Text("Consulta actual del centro", style = MaterialTheme.typography.titleSmall)
                    }
                    AlertasMeteorologicas(resumen, clima)
                    if (clima != null) DatosMeteorologiaMaritima(clima)
                    if (guardada == null && onConsultarClima != null) {
                        TextButton(onClick = onConsultarClima, enabled = !climaActual.cargando) {
                            Text(if (clima == null) "Consultar condiciones actuales" else "Actualizar consulta del centro")
                        }
                    }
                }
            }
            if (envio != null) item {
                AquaSectionCard(title = "Sincronización") {
                    com.duoc.aquaflow.ui.components.EstadoSincronizacion(envio)
                }
            }

            if (onActualizar != null) item {
                TextButton(onClick = onActualizar, enabled = !ocupado) { Text("Actualizar expediente") }
            }
            if (expedienteRemoto != null) {
                val pendienteEnvio = !expedienteRemoto.publicado && faena.cierre == null
                val retirar = onRetirar.takeIf { expedienteRemoto.version != null && decision == null }
                if (pendienteEnvio || retirar != null) item {
                    AquaSectionCard(title = "Estado del expediente en el servidor") {
                        if (pendienteEnvio) Text("Pendiente de envío por el supervisor.")
                        if (retirar != null) {
                            TextButton(onClick = { confirmarRetiro = true }, enabled = !ocupado) {
                                Text("Retirar expediente enviado")
                            }
                        }
                    }
                }
            }
            if (onEditarExpediente != null && decision == null && faena.cierre == null) item {
                TextButton(onClick = onEditarExpediente, enabled = !ocupado) { Text("Editar prechequeo") }
            }
            if (expedienteRemoto?.alertas?.isNotEmpty() == true) item {
                AquaSectionCard(title = "Revisión de alertas de velocidad") {
                    expedienteRemoto.alertas.forEach { alerta ->
                        val movimiento = if (alerta.tipo == "ASCENSO") "Ascenso" else "Descenso"
                        Text("$movimiento: ${alerta.velocidad} m/min (límite ${alerta.limite} m/min)")
                        if (alerta.revisadaPor != null) Text("Revisada por ${alerta.revisadaPor}")
                        else if (onRevisarAlerta != null) {
                            TextButton(onClick = { onRevisarAlerta(alerta.tipo) }, enabled = !ocupado) {
                                Text("Marcar como revisada")
                            }
                        }
                    }
                }
            }
            item(key = "salud-inicial") {
                SeccionSalud(resumen.encuesta, titulo = "Salud del buzo técnico")
            }
            apertura.buzoEmergencia?.let { reserva ->
                item(key = "salud-reserva") {
                    SeccionSalud(resumen.encuesta?.delBuzoReserva(reserva.id), titulo = "Salud del buzo de reserva")
                }
            }
            item(key = "condiciones") { SeccionCondiciones(apertura) }
            item(key = "equipos") { SeccionChecklist(resumen.checklist, estados.getValue("Checklist"), apertura) }
            item(key = "ast") { SeccionAst(resumen.ast) }
            resumen.tareas?.let { tareas ->
                item(key = "tareas") {
                    SeccionDetalle(
                        titulo = "Checklist de tareas",
                        icono = Icons.AutoMirrored.Filled.Assignment,
                        subtitulo = "${tareas.items.count { it.verificada }} de ${tareas.items.size} tareas verificadas",
                        plegable = true
                    ) {
                        ListadoTareas(tareas.items)
                    }
                }
            }

            item {
                SeccionDecision(
                    vm = vm,
                    resumen = resumen,
                    decision = decision,
                    rol = rol,
                    nombreUsuario = nombreUsuario,
                    onDecidir = onDecidir,
                    motivo = ui.motivo,
                    uiError = ui.error,
                    puedeDecidir = !ocupado && if (onActualizar != null) expedienteRemoto?.publicado == true else resultado != null,
                    motivoBloqueoDecision = if (onActualizar != null && expedienteRemoto?.publicado != true)
                        "La decisión se habilita cuando el expediente esté publicado. Actualiza el expediente para consultar su estado."
                    else if (resultado == null && onActualizar == null)
                        "Falta completar: " + faltantes.joinToString(", ") + "."
                    else null,
                    ocupado = ocupado,
                    onAuditarAutorizacion = onAuditarAutorizacion,
                    semaforoRemoto = expedienteRemoto?.semaforo
                )
            }
            if (faena.intentosBloqueados.isNotEmpty()) item(key = "bitacora-bloqueos") {
                SeccionDetalle(
                    "Bitácora de bloqueos",
                    Icons.Filled.Warning,
                    subtitulo = "${faena.intentosBloqueados.size} registros",
                    plegable = true
                ) {
                    faena.intentosBloqueados.asReversed().forEach { intento ->
                        val accion = when (intento.accion) {
                            "AUTORIZAR_FAENA", "AUTORIZADA" -> "Autorizar faena"
                            "RECHAZADA" -> "Rechazar faena"
                            else -> intento.accion
                        }
                        Text(accion, style = MaterialTheme.typography.titleSmall)
                        Text("${formatearFecha(intento.fecha)} · ${intento.responsable}")
                        Text(intento.motivo, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            val propietario = rol == Rol.SUPERVISOR && apertura.supervisorACargo == nombreUsuario
            if (faena.inicio != null) item { Text("Inicio: ${formatearFecha(faena.inicio.iniciadoEn)} · ${faena.inicio.iniciadoPor}") }
            if (propietario && faena.estado == EstadoFaena.AUTORIZADA && onIniciar != null) {
                item(key = "acciones-inmersion") {
                    var mostrarTabla by androidx.compose.runtime.saveable.rememberSaveable(apertura.id) {
                        androidx.compose.runtime.mutableStateOf(false)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (consultaDescompresion != null) {
                            OutlinedButton(
                                onClick = { mostrarTabla = true },
                                enabled = !ocupado,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Consultar tabla de descompresión") }
                            if (mostrarTabla) consultaDescompresion { mostrarTabla = false }
                        }
                        Button(
                            onClick = onIniciar,
                            enabled = !ocupado && resultado != null && resultado != ResultadoFaena.REQUIERE_REVISION,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Iniciar inmersión") }
                    }
                }
            }
            val cierre = faena.cierre
            when {
                cierre != null -> item(key = "cierre-registrado") {
                    SeccionCierre(cierre)
                    SeccionSalud(cierre.saludSalida, titulo = "Chequeo médico de salida")
                    if (propietario && cierre.mediciones != null && onPublicarCierre != null) {
                        if (cierrePublicado) Text("Cierre publicado para jefatura.")
                        else OutlinedButton(onClick = onPublicarCierre, enabled = !ocupado) { Text("Enviar cierre a jefatura") }
                    }
                }
                propietario && faena.estado == EstadoFaena.EN_EJECUCION && onCerrar != null -> item {
                    SeccionDetalle(
                        titulo = "Registro posterior y cierre",
                        icono = Icons.Filled.AccessTime,
                        subtitulo = "Completa los datos al finalizar la inmersión"
                    ) {
                        Text("Encuesta de salud de salida · Buzo: ${apertura.buzoAsignado}")
                        val bloqueo = if (expedienteRemoto == null) ReglasCierre.bloqueoCritico(resumen)
                        else expedienteRemoto.semaforo?.bloqueos?.takeIf { it.isNotEmpty() }?.joinToString(" ")
                        CierreFaenaFormulario(
                            apertura.id, ocupado = ocupado, bloqueo = bloqueo,
                            familiaTablas = familiaTablas, iniciadoEn = faena.inicio?.iniciadoEn, onCerrar = onCerrar
                        )
                    }
                }
            }

            if (decision != null || !ReglasDecision.puedeDecidir(rol)) {
                item {
                    AccionFaena(
                        texto = "Volver al historial",
                        enabled = true,
                        onClick = onFinalizar
                    )
                }
            }

            item { Spacer(Modifier.height(4.dp)) }
        }
    }
}

// ---------------------------------------------------------------------------
// Cabecera
// ---------------------------------------------------------------------------

@Composable
private fun CabeceraFaena(faena: FaenaGuardada, remoto: com.duoc.aquaflow.data.remote.DetalleRemoto?) {
    val apertura = faena.resumen.apertura
    val evaluacion = ReglasDecision.evaluar(faena.resumen)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colorTema(AquaAzul, MaterialTheme.colorScheme.surfaceContainerHigh))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(color = Color.White.copy(alpha = 0.12f), shape = CircleShape) {
                    Icon(
                        Icons.Filled.Waves,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(10.dp).size(20.dp)
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        apertura.centroCultivo.ifBlank { "Centro por completar" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.DateRange,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            "${apertura.fecha.ifBlank { "Sin fecha" }}${if (apertura.hora.isNotBlank()) " · ${apertura.hora}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                EstadoPildora(faena.estado)
            }

            val semaforo = remoto?.semaforo
            val resultado = when (semaforo?.nivel) {
                "ROJO" -> com.duoc.aquaflow.model.ResultadoFaena.REQUIERE_REVISION
                "AMARILLO" -> com.duoc.aquaflow.model.ResultadoFaena.OBSERVADO
                "VERDE" -> com.duoc.aquaflow.model.ResultadoFaena.CUMPLE
                else -> evaluacion.resultado
            }
            SemaforoFaena(resultado)
            val motivos = semaforo?.let { it.bloqueos + it.observaciones } ?: evaluacion.motivos
            if (motivos.isNotEmpty()) {
                MotivosCabecera(
                    motivos = motivos,
                    critico = resultado == ResultadoFaena.REQUIERE_REVISION
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PersonaCabecera(
                    etiqueta = "Buzo",
                    nombre = apertura.buzoAsignado,
                    modifier = Modifier.weight(1f)
                )
                PersonaCabecera(
                    etiqueta = "Supervisor",
                    nombre = apertura.supervisorACargo,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MotivosCabecera(motivos: List<String>, critico: Boolean) {
    val titulo = if (critico) "Motivos de revisión" else "Observaciones"
    val cantidad = if (motivos.size == 1) "1 registro" else "${motivos.size} registros"
    var expandida by rememberSaveable(critico) { mutableStateOf(critico) }
    Surface(color = Color.White.copy(alpha = 0.09f), shape = MaterialTheme.shapes.small) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .toggleable(expandida, role = Role.Button, onValueChange = { expandida = it })
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (critico) Icons.Filled.Warning else Icons.Filled.Info,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(titulo, style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Text(cantidad, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                }
                Icon(
                    Icons.Filled.ExpandMore,
                    contentDescription = if (expandida) "Contraer $titulo" else "Expandir $titulo",
                    tint = Color.White,
                    modifier = Modifier.rotate(if (expandida) 180f else 0f)
                )
            }
            if (expandida) {
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    motivos.forEach { motivo ->
                        HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
                        Text(
                            motivo,
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EstadoPildora(estado: EstadoFaena) {
    val color = colorEstado(estado)
    Surface(color = color.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(7.dp).background(color, CircleShape))
            Spacer(Modifier.width(7.dp))
            Text(
                estado.etiqueta,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun PersonaCabecera(etiqueta: String, nombre: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            Icons.Filled.Person,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(18.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f)
            )
            Text(
                nombre.ifBlank { "Por completar" },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun colorEstado(estado: EstadoFaena): Color = when (estado) {
    EstadoFaena.PRECHEQUEO -> AquaAzulAccion
    EstadoFaena.EN_EJECUCION, EstadoFaena.AUTORIZADA -> AquaVerde
    EstadoFaena.RECHAZADA -> Color(0xFFFF8A80)
    EstadoFaena.CERRADA -> Color(0xFFB0BEC5)
}

// ---------------------------------------------------------------------------
// Métricas
// ---------------------------------------------------------------------------

@Composable
private fun FilaMetricas(faena: FaenaGuardada) {
    val encuesta = faena.resumen.encuesta?.takeIf { ReglasSecciones.encuesta(it) == EstadoSeccion.COMPLETA }
    val cierre = faena.cierre

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MetricaResumen(
            etiqueta = "Inmersión",
            valor = cierre?.let { "${it.duracionMinutos} min" } ?: "—",
            detalle = if (cierre != null) "Registrada" else "Sin cierre",
            icono = Icons.Filled.AccessTime,
            modifier = Modifier.weight(1f)
        )
        MetricaResumen(
            etiqueta = "Presión",
            valor = encuesta?.let { "${it.sistolica}/${it.diastolica}" } ?: "—",
            detalle = "mmHg",
            icono = Icons.Filled.Favorite,
            modifier = Modifier.weight(1f)
        )
        MetricaResumen(
            etiqueta = "Saturación",
            valor = encuesta?.let { "${it.saturacion}%" } ?: "—",
            detalle = "O₂",
            icono = Icons.Filled.Air,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MetricaResumen(
    etiqueta: String,
    valor: String,
    detalle: String,
    icono: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                valor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Column {
                Text(
                    etiqueta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    detalle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Secciones
// ---------------------------------------------------------------------------

@Composable
private fun SeccionSalud(encuesta: EncuestaSalud?, titulo: String = "Chequeo médico") {
    val estado = ReglasSecciones.encuesta(encuesta)
    SeccionDetalle(
        titulo = titulo,
        icono = Icons.Filled.Favorite,
        subtitulo = listOfNotNull(
            estado.texto,
            encuesta?.alertasEncuesta?.size?.takeIf { it > 0 }?.let { if (it == 1) "1 alerta" else "$it alertas" }
        ).joinToString(" · "),
        plegable = true
    ) {
        if (encuesta == null) {
            TextoVacio("Sin registro de presión ni saturación para esta faena.")
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DatoSalud(
                    etiqueta = "Presión arterial",
                    valor = "${encuesta.sistolica}/${encuesta.diastolica}",
                    unidad = "mmHg",
                    modifier = Modifier.weight(1f)
                )
                DatoSalud(
                    etiqueta = "Saturación",
                    valor = "${encuesta.saturacion}",
                    unidad = "%",
                    modifier = Modifier.weight(1f)
                )
            }

            if (estado == EstadoSeccion.COMPLETA) SemaforoSalud(
                Reglas.nivelSalud(
                    encuesta.sistolica,
                    encuesta.diastolica,
                    encuesta.saturacion,
                    encuesta.alertasEncuesta.size
                )
            )

            if (encuesta.alertasEncuesta.isEmpty()) {
                Text(
                    "Sin alertas declaradas en la encuesta.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Alertas declaradas",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    encuesta.alertasEncuesta.forEach { alerta ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(alerta, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Respuestas de la encuesta", style = MaterialTheme.typography.labelLarge)
            com.duoc.aquaflow.model.PREGUNTAS_SALUD.forEach { pregunta ->
                Text(
                    "$pregunta: ${encuesta.respuestas[pregunta]?.let { if (it) "Sí" else "No" } ?: "Sin responder"}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun SeccionCondiciones(apertura: PreChequeo) {
    SeccionDetalle(
        titulo = "Condiciones iniciales",
        icono = Icons.Filled.CheckCircle,
        subtitulo = "Apertura: ${ReglasSecciones.apertura(apertura).texto}",
        plegable = true
    ) {
        FilaCondicion("Condiciones generales listas", apertura.condicionesListas)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        FilaCondicion("Embarcación lista", apertura.embarcacionLista)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        FilaCondicion("Comunicaciones operativas", apertura.comunicacionesOperativas)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Ficha del buzo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text("Centro ID: ${apertura.centroId.ifBlank { "Sin registrar" }}")
        Text("Buzo ID: ${apertura.buzoId.ifBlank { "Sin registrar" }}")
        Text("Edad: ${apertura.edadBuzo} años · IMC: ${apertura.imcBuzo}")
        Text("Examen preocupacional: ${if (apertura.examenPreocupacionalVigente == true) "Vigente" else "No vigente"} · hasta ${apertura.vigenciaExamenPreocupacional.ifBlank { "sin fecha" }}")
        Text("Puntaje Calbuco: ${apertura.puntajeCalbuco ?: "Sin registrar"}")
        Text("Test de esfuerzo: ${if (apertura.testEsfuerzoVigente == true) "Vigente" else "No vigente"} · hasta ${apertura.vigenciaTestEsfuerzo.ifBlank { "sin fecha" }}")
        apertura.buzoEmergencia?.let { Text("Buzo de emergencia: ${it.nombre}") }
        FilaCondicion("Buzo de emergencia disponible", apertura.buzoEmergenciaDisponible)
    }
}

@Composable
private fun SeccionChecklist(checklist: ChecklistFaena?, estado: EstadoSeccion, apertura: PreChequeo) {
    val items = checklist?.items.orEmpty()
    val conformes = items.count { it.estado == EstadoEquipo.CUMPLE }
    val fotos = checklist?.fotosDeBuzosAsignados(apertura.buzoEmergencia?.id).orEmpty()

    SeccionDetalle(
        titulo = "Checklist de equipos",
        icono = Icons.Filled.CheckCircle,
        subtitulo = "Estado: ${estado.texto} · $conformes de ${items.size} conformes",
        plegable = true
    ) {
        if (items.isEmpty()) {
            TextoVacio("El checklist de equipos aún no está registrado.")
        } else {
            items.forEachIndexed { indice, item ->
                if (indice > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaEquipo(item)
            }
        }

        if (fotos.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                "Evidencias fotográficas (${fotos.size})",
                style = MaterialTheme.typography.labelLarge
            )
            EvidenciasGaleria(requireNotNull(checklist), apertura.buzoAsignado, apertura.buzoEmergencia)
        }
    }
}

@Composable
private fun SeccionAst(ast: FormularioAst?) {
    val estado = ReglasSecciones.ast(ast)
    SeccionDetalle(
        titulo = "Análisis de seguridad (AST)",
        icono = Icons.AutoMirrored.Filled.Assignment,
        subtitulo = when {
            ast == null -> estado.texto
            ast.requiereNuevoAst -> "Requiere un nuevo AST"
            else -> "${estado.texto} · ${ast.pasos.size} pasos · ${ast.pasos.count { it.critico }} riesgos críticos"
        },
        plegable = true
    ) {
        if (ast == null) {
            TextoVacio("El AST aún no está registrado.")
        } else {
            Text(
                ast.tipologia.ifBlank { "Tarea sin tipificar" },
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            if (estado == EstadoSeccion.COMPLETA) SemaforoAst(ast.resultado)

            if (ast.requiereNuevoAst) {
                Aviso(
                    texto = "Requiere un nuevo AST antes de continuar.",
                    fondo = MaterialTheme.colorScheme.errorContainer,
                    contenido = MaterialTheme.colorScheme.onErrorContainer,
                    icono = Icons.Filled.Warning
                )
            }

            if (ast.pasos.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Pasos de la tarea", style = MaterialTheme.typography.labelLarge)
                ast.pasos.forEachIndexed { indice, paso ->
                    if (indice > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PasoAstDetalle(paso, indice + 1)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Verificación inicial", style = MaterialTheme.typography.labelLarge)
            PREGUNTAS_AST.forEachIndexed { indice, pregunta ->
                val respuesta = ast.respuestas.getOrNull(indice)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        when (respuesta) {
                            true -> Icons.Filled.CheckCircle
                            false -> Icons.Filled.Cancel
                            null -> Icons.Filled.Info
                        },
                        contentDescription = null,
                        tint = when (respuesta) {
                            true -> AquaVerde
                            false -> MaterialTheme.colorScheme.error
                            null -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "${indice + 1}. ${pregunta.texto}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    if (pregunta.critica) {
                        Text(
                            "Crítica",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeccionDecision(
    vm: ResumenFaenaViewModel,
    resumen: ResumenFaena,
    decision: RegistroDecision?,
    rol: Rol,
    nombreUsuario: String,
    onDecidir: (RegistroDecision) -> Unit,
    motivo: String,
    uiError: String?,
    puedeDecidir: Boolean,
    motivoBloqueoDecision: String?,
    ocupado: Boolean,
    onAuditarAutorizacion: ((String) -> Unit)?,
    semaforoRemoto: com.duoc.aquaflow.data.remote.SemaforoRemoto?
) {
    val rojo = semaforoRemoto?.let { it.nivel == "ROJO" }
        ?: (ReglasDecision.evaluar(resumen).resultado == com.duoc.aquaflow.model.ResultadoFaena.REQUIERE_REVISION)
    SeccionDetalle(
        titulo = "Decisión",
        icono = Icons.AutoMirrored.Filled.Assignment,
        subtitulo = decision?.decision?.texto ?: "Autorización de la jefatura",
        plegable = decision != null || !ReglasDecision.puedeDecidir(rol)
    ) {
        when {
            decision != null -> {
                val autorizada = decision.decision == Decision.AUTORIZADA
                val color = if (autorizada) AquaVerde else MaterialTheme.colorScheme.error

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = color.copy(alpha = 0.12f), shape = CircleShape) {
                        Icon(
                            if (autorizada) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.padding(10.dp).size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            decision.decision.texto,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = color
                        )
                        Text(
                            "Registrada por ${decision.decididoPor.ifBlank { "usuario no registrado" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (decision.motivo.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                "Motivo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(decision.motivo, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            !ReglasDecision.puedeDecidir(rol) -> {
                Text(
                    "Solo la jefatura autoriza o rechaza la faena. Ya quedó guardada en el dispositivo para su revisión.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            else -> {
                motivoBloqueoDecision?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (rojo) {
                    Text(
                        "Autorización bloqueada: el expediente está en rojo. Una justificación no puede omitir un bloqueo crítico.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (onAuditarAutorizacion != null) {
                        TextButton(enabled = !ocupado, onClick = { onAuditarAutorizacion(motivo.trim()) }) {
                            Text("Registrar intento bloqueado")
                        }
                    }
                }
                Text(
                    "Revisa el expediente y registra la decisión de la jefatura.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = motivo,
                    onValueChange = vm::cambiarMotivo,
                    label = { Text("Motivo de la decisión (obligatorio)") },
                    modifier = Modifier.fillMaxWidth()
                )
                uiError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        enabled = puedeDecidir && !rojo && motivo.isNotBlank(),
                        onClick = {
                            if (semaforoRemoto != null) onDecidir(RegistroDecision(Decision.AUTORIZADA, motivo, nombreUsuario))
                            else vm.decidir(Decision.AUTORIZADA, resumen, rol, nombreUsuario)?.let(onDecidir)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Autorizar") }
                    OutlinedButton(
                        enabled = puedeDecidir && motivo.isNotBlank(),
                        onClick = {
                            if (semaforoRemoto != null) onDecidir(RegistroDecision(Decision.RECHAZADA, motivo, nombreUsuario))
                            else vm.decidir(Decision.RECHAZADA, resumen, rol, nombreUsuario)?.let(onDecidir)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Rechazar") }
                }
            }
        }
    }
}

@Composable
private fun SeccionCierre(cierre: RegistroCierre) {
    SeccionDetalle(
        titulo = "Cierre de faena",
        icono = Icons.Filled.AccessTime,
        subtitulo = "${cierre.duracionMinutos} min de inmersión",
        plegable = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DatoCompacto(
                etiqueta = "Tiempo de inmersión",
                valor = "${cierre.duracionMinutos} min",
                modifier = Modifier.weight(1f)
            )
            DatoCompacto(
                etiqueta = "Revisión de salida",
                valor = if (cierre.revisionSalida) "Realizada" else "Pendiente",
                modifier = Modifier.weight(1f)
            )
        }

        cierre.mediciones?.let { DatosMediciones(it) }
        if (cierre.observaciones.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        "Observaciones",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(cierre.observaciones, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Text(
            "Cerrada por ${cierre.cerradoPor.ifBlank { "usuario no registrado" }}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (cierre.cerradoEn > 0L) {
            Text(
                formatearFecha(cierre.cerradoEn),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Piezas reutilizables
// ---------------------------------------------------------------------------

@Composable
private fun SeccionDetalle(
    titulo: String,
    icono: ImageVector,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    plegable: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit
) {
    var expandida by rememberSaveable(titulo) { mutableStateOf(false) }
    val colores = MaterialTheme.colorScheme
    val fondoCabecera by animateColorAsState(
        if (plegable && expandida) colores.primaryContainer else colores.surface,
        label = "Fondo de sección"
    )
    val giro by animateFloatAsState(if (expandida) 180f else 0f, label = "Flecha de sección")
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (plegable && expandida) colores.primary.copy(alpha = 0.35f) else colores.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            val interaccion = if (plegable) Modifier.toggleable(
                value = expandida,
                role = Role.Button,
                onValueChange = { expandida = it }
            ) else Modifier
            Row(
                modifier = Modifier.fillMaxWidth().background(fondoCabecera).then(interaccion)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (plegable && expandida) colores.surface else colores.primaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(
                        icono,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(9.dp).size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    subtitulo?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (plegable) {
                    Surface(
                        color = if (expandida) colores.primary else colores.secondaryContainer,
                        contentColor = if (expandida) colores.onPrimary else colores.primary,
                        shape = CircleShape
                    ) {
                        Icon(
                            Icons.Filled.ExpandMore,
                            contentDescription = if (expandida) "Contraer $titulo" else "Expandir $titulo",
                            modifier = Modifier.padding(7.dp).size(20.dp).rotate(giro)
                        )
                    }
                }
            }
            if (!plegable || expandida) {
                if (plegable) HorizontalDivider(color = colores.outlineVariant)
                Column(
                    modifier = Modifier.fillMaxWidth().padding(
                        start = 18.dp, end = 18.dp, top = if (plegable) 16.dp else 0.dp, bottom = 18.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    content = contenido
                )
            }
        }
    }
}

@Composable
private fun DatoSalud(
    etiqueta: String,
    valor: String,
    unidad: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                valor,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                unidad,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DatoCompacto(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                valor,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun FilaCondicion(texto: String, valor: Boolean?) {
    val color = when (valor) {
        true -> AquaVerde
        false -> MaterialTheme.colorScheme.error
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val icono = when (valor) {
        true -> Icons.Filled.CheckCircle
        false -> Icons.Filled.Cancel
        null -> Icons.Filled.Info
    }
    val estado = when (valor) {
        true -> "Sí"
        false -> "No"
        null -> "Sin responder"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(estado, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
private fun FilaEquipo(item: ItemEquipamiento) {
    val color = when (item.estado) {
        EstadoEquipo.CUMPLE -> AquaVerde
        EstadoEquipo.NO_CUMPLE -> MaterialTheme.colorScheme.error
        EstadoEquipo.OBSERVADO -> SemaforoAmarillo
        EstadoEquipo.PENDIENTE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val icono = when (item.estado) {
        EstadoEquipo.CUMPLE -> Icons.Filled.CheckCircle
        EstadoEquipo.NO_CUMPLE -> Icons.Filled.Cancel
        EstadoEquipo.OBSERVADO -> Icons.Filled.Warning
        EstadoEquipo.PENDIENTE -> Icons.Filled.Info
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                item.titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            val referencia = listOf(item.categoria, item.badge)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (referencia.isNotBlank()) {
                Text(
                    referencia,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (item.notas.isNotBlank()) {
                Text(
                    item.notas,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
            Text(
                textoEstado(item.estado),
                style = MaterialTheme.typography.labelSmall,
                color = color,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun PasoAstDetalle(paso: PasoAst, numero: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                "$numero. ${paso.tarea.ifBlank { "Paso sin descripción" }}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (paso.critico) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(50)) {
                    Text(
                        "Crítico",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        if (paso.peligro.isNotBlank()) {
            Text(
                "Peligro · ${paso.peligro}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (paso.control.isNotBlank()) {
            Text(
                "Control · ${paso.control}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Aviso(
    texto: String,
    fondo: Color,
    contenido: Color,
    icono: ImageVector
) {
    Surface(color = fondo, shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(icono, contentDescription = null, tint = contenido, modifier = Modifier.size(18.dp))
            Text(texto, style = MaterialTheme.typography.bodySmall, color = contenido)
        }
    }
}

@Composable
private fun TextoVacio(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private fun textoEstado(estado: EstadoEquipo): String = when (estado) {
    EstadoEquipo.CUMPLE -> "Cumple"
    EstadoEquipo.NO_CUMPLE -> "No cumple"
    EstadoEquipo.OBSERVADO -> "Observado"
    EstadoEquipo.PENDIENTE -> "Pendiente"
}

private fun formatearFecha(millis: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(millis))
