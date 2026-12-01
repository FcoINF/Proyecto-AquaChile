package com.duoc.aquaflow.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.aquaflow.data.repository.ResultadoMeteorologia
import com.duoc.aquaflow.model.CENTROS_MARITIMOS
import com.duoc.aquaflow.viewmodel.AstViewModel
import com.duoc.aquaflow.viewmodel.EncuestaSaludViewModel
import com.duoc.aquaflow.viewmodel.FaenaViewModel
import com.duoc.aquaflow.viewmodel.MeteorologiaUi

enum class SeccionResumen { APERTURA, EQUIPOS, EVIDENCIA, AST, SALUD, TAREAS }

@Composable
fun EditorResumenFaena(seccion: SeccionResumen, faena: FaenaViewModel, onCerrar: () -> Unit) {
    val ui by faena.ui.collectAsState()
    val apertura = ui.apertura
    val cerrar = {
        if (!ui.ocupado) {
            faena.limpiarError()
            onCerrar()
        }
    }
    LaunchedEffect(seccion) { faena.limpiarError() }

    Surface(
        modifier = Modifier.fillMaxWidth(0.96f).fillMaxHeight(0.94f),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.background
    ) {
        BackHandler(onBack = cerrar)
        when (seccion) {
            SeccionResumen.APERTURA -> {
                var borrador by remember(apertura.id) { mutableStateOf(apertura) }
                var imcTexto by remember(apertura.id) { mutableStateOf<String?>(null) }
                AperturaFaenaScreen(
                    ui = ui.copy(apertura = borrador, imcTexto = imcTexto),
                    onCambiar = { borrador = it },
                    onGuardar = {},
                    onRecuperar = {},
                    onContinuar = { faena.actualizarAperturaDesdeResumen(borrador, onCerrar) },
                    onSalir = cerrar,
                    meteorologia = MeteorologiaUi(
                        centro = CENTROS_MARITIMOS.find { it.id == apertura.centroId },
                        resultado = apertura.meteorologia?.let { ResultadoMeteorologia.Disponible(it) }
                    ),
                    onEditarImc = { texto ->
                        if (texto.matches(Regex("[0-9]{0,3}([.,][0-9]{0,2})?"))) {
                            imcTexto = texto
                            borrador = borrador.copy(imcBuzo = texto.replace(',', '.').toDoubleOrNull() ?: 0.0)
                        }
                    },
                    editandoResumen = true
                )
            }
            SeccionResumen.EQUIPOS, SeccionResumen.EVIDENCIA -> ChecklistScreen(
                ocupado = ui.ocupado,
                errorExterno = ui.error,
                faenaId = apertura.id,
                checklistInicial = ui.checklist,
                centroCultivo = apertura.centroCultivo,
                supervisor = apertura.supervisorACargo,
                buzoTitular = apertura.buzoAsignado,
                buzoReserva = apertura.buzoEmergencia,
                onGuardar = { faena.registrarChecklist(it, desdeResumen = true, alGuardar = onCerrar) },
                onGuardarBorrador = {},
                onVolver = cerrar,
                editandoResumen = true,
                soloEvidencia = seccion == SeccionResumen.EVIDENCIA
            )
            SeccionResumen.AST -> {
                val vm: AstViewModel = viewModel()
                LaunchedEffect(vm) { ui.ast?.let(vm::cargar) }
                AstScreen(
                    vm = vm,
                    centro = apertura.centroCultivo,
                    fecha = apertura.fecha,
                    ocupado = ui.ocupado,
                    errorExterno = ui.error,
                    onGuardar = { faena.registrarAst(it, desdeResumen = true, alGuardar = onCerrar) },
                    onGuardarBorrador = {},
                    onVolver = cerrar,
                    editandoResumen = true
                )
            }
            SeccionResumen.SALUD -> {
                val vm: EncuestaSaludViewModel = viewModel(key = "salud-resumen-${apertura.id}")
                LaunchedEffect(vm) { ui.encuesta?.let(vm::cargar) }
                val reserva = apertura.buzoEmergencia
                val vmReserva: EncuestaSaludViewModel? = if (reserva != null) {
                    viewModel(key = "salud-reserva-resumen-${apertura.id}-${reserva.id}")
                } else null
                LaunchedEffect(vmReserva) {
                    ui.encuesta?.delBuzoReserva(reserva?.id)?.let { vmReserva?.cargar(it) }
                }
                EncuestaSaludScreen(
                    vm = vm,
                    vmReserva = vmReserva,
                    buzoReserva = reserva,
                    buzo = apertura.buzoAsignado,
                    centroCultivo = apertura.centroCultivo,
                    ocupado = ui.ocupado,
                    errorExterno = ui.error,
                    onGuardar = { faena.registrarEncuesta(it, desdeResumen = true, alGuardar = onCerrar) },
                    onGuardarBorrador = {},
                    onVolver = cerrar,
                    editandoResumen = true
                )
            }
            SeccionResumen.TAREAS -> TareasScreen(
                id = apertura.id,
                inicial = ui.tareas,
                ocupado = ui.ocupado,
                errorExterno = ui.error,
                onGuardar = { faena.registrarTareas(it, desdeResumen = true, alGuardar = onCerrar) },
                onBorrador = {},
                onVolver = cerrar,
                editandoResumen = true
            )
        }
    }
}
