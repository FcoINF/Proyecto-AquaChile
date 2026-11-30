package com.duoc.aquaflow.ui.screens

import com.duoc.aquaflow.ui.components.ListadoTareas
import com.duoc.aquaflow.ui.components.BarraFaena
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duoc.aquaflow.domain.Reglas
import com.duoc.aquaflow.domain.ReglasDecision
import com.duoc.aquaflow.domain.ReglasSecciones
import com.duoc.aquaflow.model.Decision
import com.duoc.aquaflow.model.EstadoEquipo
import com.duoc.aquaflow.model.EstadoSeccion
import com.duoc.aquaflow.model.PreChequeo
import com.duoc.aquaflow.model.RegistroDecision
import com.duoc.aquaflow.model.ResultadoFaena
import com.duoc.aquaflow.model.ResumenFaena
import com.duoc.aquaflow.model.Rol
import com.duoc.aquaflow.model.fotosAsociadasPorEquipo
import com.duoc.aquaflow.ui.components.AlertasMeteorologicas
import com.duoc.aquaflow.ui.components.AquaSectionCard
import com.duoc.aquaflow.ui.components.DatosMediciones
import com.duoc.aquaflow.ui.components.ListadoTareas
import com.duoc.aquaflow.ui.components.DatosMeteorologiaMaritima
import com.duoc.aquaflow.ui.components.SemaforoAst
import com.duoc.aquaflow.ui.components.SemaforoFaena
import com.duoc.aquaflow.ui.components.SemaforoSalud
import com.duoc.aquaflow.ui.theme.AquaFlowTheme
import com.duoc.aquaflow.viewmodel.ResumenFaenaViewModel

// Muestra todo lo recolectado y, si el usuario es de la jefatura, permite autorizar o rechazar.
// No decide nada: valida el ViewModel y calculan las reglas del dominio.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResumenFaenaScreen(
    vm: ResumenFaenaViewModel,
    resumen: ResumenFaena,
    decision: RegistroDecision?,
    rol: Rol,
    nombreUsuario: String,
    onDecidir: (RegistroDecision) -> Unit,
    onVolver: () -> Unit,
    onFinalizar: () -> Unit,
    modoDemo: Boolean = false,
    textoFinalizar: String = "Ir al inicio",
    // Error que no nace en esta pantalla (por ejemplo, al guardar la decisión en el dispositivo)
    cierre: com.duoc.aquaflow.model.RegistroCierre? = null,
    onCerrar: ((com.duoc.aquaflow.model.RegistroCierre) -> Unit)? = null,
    ocupado: Boolean = false,
    errorExterno: String? = null
) {
    val ui by vm.ui.collectAsState()
    val resultado = ReglasDecision.resultado(resumen)
    val faltantes = ReglasDecision.faltantes(resumen, exigirRiesgos = decision == null)
    val apertura = resumen.apertura
    val estados = ReglasSecciones.estados(resumen, exigirRiesgos = decision == null)

    com.duoc.aquaflow.ui.components.Guardando(ocupado || ui.enviando)
    Scaffold(
        topBar = {
            BarraFaena(
                titulo = "Resumen de faena",
                onVolver = onVolver,
                habilitada = !ocupado && !ui.enviando
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxWidth().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Revisión de la operación", style = MaterialTheme.typography.headlineSmall)
                Text("Revisa los antecedentes de la faena.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val evaluacion = ReglasDecision.evaluar(resumen)
            AquaSectionCard(title = "Estado de la faena", icon = Icons.Default.Shield) {
                SemaforoFaena(evaluacion.resultado)
                if (evaluacion.motivos.isNotEmpty()) {
                    Text(
                        "${evaluacion.motivos.size} observaciones en el expediente",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            if (evaluacion.motivos.isNotEmpty()) {
                AquaSectionCard(title = "Motivos de revisión", icon = Icons.Default.Info, collapsible = true) {
                    evaluacion.motivos.forEach { Text(it) }
                }
            }
            if (faltantes.isNotEmpty()) {
                AquaSectionCard(title = "Resumen incompleto", icon = Icons.Default.Info) {
                    Text(
                        "Falta: ${faltantes.joinToString()}",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            AquaSectionCard(title = "Pronóstico marítimo", subtitle = "Open-Meteo · Consulta registrada en la apertura", icon = Icons.Default.Waves) {
                val clima = apertura.meteorologia
                AlertasMeteorologicas(resumen, clima)
                if (clima != null) DatosMeteorologiaMaritima(clima)
                else Text("No hay una consulta meteorológica guardada.")
                Text("Contrasta el pronóstico con la verificación en terreno.", style = MaterialTheme.typography.bodySmall)
            }

            AquaSectionCard(title = "Apertura", subtitle = estados.getValue("Apertura").texto, icon = Icons.Default.Work, collapsible = true) {
                Text(apertura.centroCultivo.ifBlank { "Centro sin definir" })
                Text("${apertura.fecha} ${apertura.hora}".trim())
                Text("Buzo: ${apertura.buzoAsignado.ifBlank { "sin asignar" }}")
                Text("Supervisor: ${apertura.supervisorACargo.ifBlank { "sin asignar" }}")
            }

            AquaSectionCard(title = "Checklist de equipos", subtitle = estados.getValue("Checklist").texto, icon = Icons.Default.Inventory2, collapsible = true) {
                val items = resumen.checklist?.items.orEmpty()
                if (resumen.checklist != null && items.isEmpty()) Text("Sin equipos registrados")
                items.forEach {
                    Text("${it.titulo} · ${it.estado.texto()}")
                    if (it.notas.isNotBlank()) Text("Nota · ${it.notas}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            resumen.checklist?.takeIf { it.fotosEvidencia.isNotEmpty() }?.let {
                AquaSectionCard(
                    title = "Evidencia fotográfica",
                    subtitle = "${it.fotosEvidencia.size} fotos registradas",
                    icon = Icons.Default.PhotoLibrary,
                    collapsible = true
                ) {
                    val asociaciones = it.fotosAsociadasPorEquipo()
                    val nombresPorFoto = it.items.mapNotNull { item ->
                        asociaciones[item.id]?.let { referencia -> referencia to item.titulo }
                    }.toMap()
                    val categoriasPorFoto = it.items.mapNotNull { item ->
                        asociaciones[item.id]?.let { referencia -> referencia to item.categoria }
                    }.toMap()
                    com.duoc.aquaflow.ui.components.EvidenciasGaleria(
                        fotos = it.fotosEvidencia,
                        nombresPorFoto = nombresPorFoto,
                        categoriasPorFoto = categoriasPorFoto,
                        metadatos = it.metadatosPorFoto
                    )
                }
            }

            AquaSectionCard(title = "AST", subtitle = estados.getValue("AST").texto, icon = Icons.AutoMirrored.Filled.Assignment, collapsible = true) {
                val ast = resumen.ast
                if (ast != null) {
                    Text(ast.tipologia)
                    Text("Pasos: ${ast.pasos.size} · Riesgos críticos: ${ast.pasos.count { it.critico }}")
                    if (ast.requiereNuevoAst) Text("Requiere un nuevo AST")
                    if (estados.getValue("AST") == EstadoSeccion.COMPLETA) SemaforoAst(ast.resultado)
                }
            }

            AquaSectionCard(title = "Salud", subtitle = estados.getValue("Encuesta de salud").texto, icon = Icons.Default.FavoriteBorder, collapsible = true) {
                val encuesta = resumen.encuesta
                if (encuesta == null) {
                    Text("Sin mediciones registradas.")
                } else {
                    if (encuesta.sistolica > 0 && encuesta.diastolica > 0) {
                        Text("Presión arterial: ${encuesta.sistolica}/${encuesta.diastolica} mmHg")
                    }
                    if (encuesta.saturacion > 0) Text("Saturación: ${encuesta.saturacion} %")
                    if (estados.getValue("Encuesta de salud") == EstadoSeccion.COMPLETA) {
                        SemaforoSalud(Reglas.nivelSalud(encuesta.sistolica, encuesta.diastolica, encuesta.saturacion, encuesta.alertasEncuesta.size))
                    }
                    encuesta.alertasEncuesta.forEach { pregunta ->
                        Text("Alerta: $pregunta", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            AquaSectionCard(title = "Checklist de tareas", subtitle = estados.getValue("Checklist de tareas").texto, icon = Icons.Default.Checklist, collapsible = true) {
                ListadoTareas(resumen.tareas?.items.orEmpty())
            }

            errorExterno?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (rol == Rol.SUPERVISOR) ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            AquaSectionCard(title = "Decisión", icon = Icons.Default.Gavel) {
                when {
                    // Ya decidida: se muestra el registro y se cierra el formulario
                    decision != null -> {
                        Text("${decision.decision.texto} por ${decision.decididoPor}")
                        if (decision.motivo.isNotEmpty()) Text("Motivo: ${decision.motivo}")
                        Button(onClick = onFinalizar, enabled = !ui.enviando, modifier = Modifier.fillMaxWidth()) { Text(textoFinalizar) }
                    }
                    // El supervisor no decide: su parte termina aquí, con la faena guardada para la jefatura
                    !ReglasDecision.puedeDecidir(rol) -> {
                        Text(
                            if (modoDemo) {
                                "Modo demo: la faena se mantiene durante esta sesión y puedes continuar recorriendo la aplicación."
                            } else {
                                "Solo la jefatura autoriza o rechaza la faena. Ya quedó guardada en el dispositivo para su revisión."
                            }
                        )
                        Button(onClick = onFinalizar, enabled = !ui.enviando, modifier = Modifier.fillMaxWidth()) { Text(textoFinalizar) }
                    }
                    else -> {
                        OutlinedTextField(
                            value = ui.motivo,
                            onValueChange = vm::cambiarMotivo,
                            label = { Text("Motivo de la decisión (obligatorio)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = resultado != null && resultado != ResultadoFaena.REQUIERE_REVISION && !ocupado && !ui.enviando && ui.motivo.isNotBlank(),
                                onClick = { vm.decidir(Decision.AUTORIZADA, resumen, rol, nombreUsuario)?.let(onDecidir) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Autorizar") }
                            OutlinedButton(
                                enabled = resultado != null && !ocupado && !ui.enviando && ui.motivo.isNotBlank(),
                                onClick = { vm.decidir(Decision.RECHAZADA, resumen, rol, nombreUsuario)?.let(onDecidir) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Rechazar") }
                        }
                    }
                }
            }
            if (cierre != null) {
                AquaSectionCard(title = "Faena cerrada", icon = Icons.AutoMirrored.Filled.FactCheck, collapsible = true) {
                    Text("Tiempo de inmersión: ${cierre.duracionMinutos} minutos")
                    cierre.mediciones?.let { DatosMediciones(it) }
                    Text("Observaciones: ${cierre.observaciones}")
                    Text("Revisión de salida: ${if (cierre.revisionSalida) "realizada" else "pendiente"}")
                    Text("Cerrada por ${cierre.cerradoPor}")
                    Text(java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(cierre.cerradoEn)))
                }
            }

        }
    }
}

private fun EstadoEquipo.texto() = when (this) {
    EstadoEquipo.CUMPLE -> "Cumple"
    EstadoEquipo.NO_CUMPLE -> "No cumple"
    EstadoEquipo.OBSERVADO -> "Observado"
    EstadoEquipo.PENDIENTE -> "Pendiente"
}

@Preview(showBackground = true)
@Composable
fun ResumenFaenaScreenPreview() {
    AquaFlowTheme {
        ResumenFaenaScreen(
            vm = ResumenFaenaViewModel(),
            resumen = ResumenFaena(
                apertura = PreChequeo(
                    centroCultivo = "Centro Demo Nébula",
                    fecha = "20/10/2026",
                    hora = "09:30",
                    buzoAsignado = "Buzo Demo Bravo",
                    supervisorACargo = "Carlos Supervisor"
                ),
                checklist = null,
                ast = null,
                encuesta = null
            ),
            decision = null,
            rol = Rol.JEFE,
            nombreUsuario = "Jefe Operaciones",
            onDecidir = {},
            onVolver = {},
            onFinalizar = {}
        )
    }
}
