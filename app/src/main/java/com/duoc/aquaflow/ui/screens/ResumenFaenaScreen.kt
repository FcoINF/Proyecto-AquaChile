package com.duoc.aquaflow.ui.screens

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
import com.duoc.aquaflow.ui.components.CampoResumen
import com.duoc.aquaflow.ui.components.DatosMediciones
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
    errorExterno: String? = null,
    onEditar: ((SeccionResumen) -> Unit)? = null
) {
    val ui by vm.ui.collectAsState()
    val resultado = ReglasDecision.resultado(resumen)
    val faltantes = ReglasDecision.faltantes(resumen, exigirRiesgos = decision == null)
    val apertura = resumen.apertura
    val editar = onEditar.takeIf { rol == Rol.SUPERVISOR && decision == null && !ocupado && !ui.enviando }
    fun accion(seccion: SeccionResumen): (() -> Unit)? =
        editar?.let { callback -> { callback(seccion) } }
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
                    evaluacion.motivos.forEach { CampoResumen("Observación", it) }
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
                if (clima != null) DatosMeteorologiaMaritima(clima) { etiqueta, valor -> CampoResumen(etiqueta, valor) }
                else CampoResumen("Consulta", "Sin pronóstico guardado")
                CampoResumen("Verificación en terreno", "Contrasta el pronóstico con las condiciones observadas.")
            }

            AquaSectionCard(title = "Apertura", subtitle = estados.getValue("Apertura").texto, icon = Icons.Default.Work, collapsible = true, onEdit = accion(SeccionResumen.APERTURA)) {
                CampoResumen("Centro de cultivo", apertura.centroCultivo)
                CampoResumen("Fecha", apertura.fecha)
                CampoResumen("Hora", apertura.hora)
                CampoResumen("Buzo", apertura.buzoAsignado)
                CampoResumen("Supervisor", apertura.supervisorACargo)
            }

            AquaSectionCard(title = "Checklist de equipos", subtitle = estados.getValue("Checklist").texto, icon = Icons.Default.Inventory2, collapsible = true, onEdit = accion(SeccionResumen.EQUIPOS)) {
                val items = resumen.checklist?.items.orEmpty()
                if (resumen.checklist != null && items.isEmpty()) Text("Sin equipos registrados")
                items.forEach {
                    CampoResumen(
                        etiqueta = it.titulo,
                        valor = listOf(it.estado.texto(), it.notas).filter { dato -> dato.isNotBlank() }.joinToString("\n")
                    )
                }
            }

            val checklist = resumen.checklist
            if (editar != null || checklist?.fotosEvidencia?.isNotEmpty() == true) {
                AquaSectionCard(
                    title = "Evidencia fotográfica",
                    subtitle = "${checklist?.fotosEvidencia?.size ?: 0} fotos registradas",
                    icon = Icons.Default.PhotoLibrary,
                    collapsible = true,
                    onEdit = accion(SeccionResumen.EVIDENCIA)
                ) {
                    if (checklist == null || checklist.fotosEvidencia.isEmpty()) {
                        Text("Sin fotos registradas", style = MaterialTheme.typography.bodyMedium)
                        return@AquaSectionCard
                    }
                    val asociaciones = checklist.fotosAsociadasPorEquipo()
                    val nombresPorFoto = checklist.items.mapNotNull { item ->
                        asociaciones[item.id]?.let { referencia -> referencia to item.titulo }
                    }.toMap()
                    val categoriasPorFoto = checklist.items.mapNotNull { item ->
                        asociaciones[item.id]?.let { referencia -> referencia to item.categoria }
                    }.toMap()
                    com.duoc.aquaflow.ui.components.EvidenciasGaleria(
                        fotos = checklist.fotosEvidencia,
                        nombresPorFoto = nombresPorFoto,
                        categoriasPorFoto = categoriasPorFoto,
                        metadatos = checklist.metadatosPorFoto
                    )
                }
            }

            AquaSectionCard(title = "AST", subtitle = estados.getValue("AST").texto, icon = Icons.AutoMirrored.Filled.Assignment, collapsible = true, onEdit = accion(SeccionResumen.AST)) {
                val ast = resumen.ast
                if (ast != null) {
                    CampoResumen("Tipología", ast.tipologia)
                    CampoResumen("Pasos", ast.pasos.size.toString())
                    CampoResumen("Riesgos críticos", ast.pasos.count { it.critico }.toString())
                    if (ast.requiereNuevoAst) CampoResumen("Revisión del AST", "Requiere un nuevo AST")
                    if (estados.getValue("AST") == EstadoSeccion.COMPLETA) SemaforoAst(ast.resultado)
                }
            }

            AquaSectionCard(title = "Salud", subtitle = estados.getValue("Encuesta de salud").texto, icon = Icons.Default.FavoriteBorder, collapsible = true, onEdit = accion(SeccionResumen.SALUD)) {
                val encuesta = resumen.encuesta
                if (encuesta == null) {
                    Text("Sin mediciones registradas.")
                } else {
                    if (encuesta.sistolica > 0 && encuesta.diastolica > 0) {
                        CampoResumen("Presión arterial", "${encuesta.sistolica}/${encuesta.diastolica} mmHg")
                    }
                    if (encuesta.saturacion > 0) CampoResumen("Saturación", "${encuesta.saturacion} %")
                    if (estados.getValue("Encuesta de salud") == EstadoSeccion.COMPLETA) {
                        SemaforoSalud(Reglas.nivelSalud(encuesta.sistolica, encuesta.diastolica, encuesta.saturacion, encuesta.alertasEncuesta.size))
                    }
                    encuesta.alertasEncuesta.forEach { pregunta ->
                        CampoResumen("Respuesta con alerta", pregunta)
                    }
                }
            }

            AquaSectionCard(title = "Checklist de tareas", subtitle = estados.getValue("Checklist de tareas").texto, icon = Icons.Default.Checklist, collapsible = true, onEdit = accion(SeccionResumen.TAREAS)) {
                val tareas = resumen.tareas?.items.orEmpty()
                if (tareas.isEmpty()) Text("Sin tareas registradas")
                tareas.forEachIndexed { indice, tarea ->
                    val estado = if (tarea.verificada) "Verificada" else "Pendiente de verificación"
                    val riesgos = tarea.riesgos?.takeIf { it.isNotBlank() }
                    CampoResumen(
                        etiqueta = "Tarea ${indice + 1} · $estado",
                        valor = listOfNotNull(
                            tarea.descripcion.ifBlank { "Tarea sin descripción" },
                            riesgos?.let { "Riesgos asociados: $it" }
                        ).joinToString("\n")
                    )
                }
            }

            errorExterno?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (rol == Rol.SUPERVISOR) ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            AquaSectionCard(title = "Decisión", icon = Icons.Default.Gavel) {
                when {
                    // Ya decidida: se muestra el registro y se cierra el formulario
                    decision != null -> {
                        CampoResumen(decision.decision.texto, decision.decididoPor)
                        if (decision.motivo.isNotEmpty()) CampoResumen("Motivo", decision.motivo)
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
                    CampoResumen("Tiempo de inmersión", "${cierre.duracionMinutos} minutos")
                    cierre.mediciones?.let { DatosMediciones(it) }
                    CampoResumen("Observaciones", cierre.observaciones)
                    CampoResumen("Revisión de salida", if (cierre.revisionSalida) "Realizada" else "Pendiente")
                    Text("Cerrada por ${cierre.cerradoPor}")
                    CampoResumen("Fecha de cierre", java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(cierre.cerradoEn)))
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
