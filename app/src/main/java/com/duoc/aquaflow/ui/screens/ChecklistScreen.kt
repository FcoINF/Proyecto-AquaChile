package com.duoc.aquaflow.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.aquaflow.data.local.EvidenciasFotos
import com.duoc.aquaflow.domain.ReglasSecciones
import com.duoc.aquaflow.model.ChecklistFaena
import com.duoc.aquaflow.model.EstadoEquipo
import com.duoc.aquaflow.model.FichaBuzo
import com.duoc.aquaflow.model.ItemEquipamiento
import com.duoc.aquaflow.model.MetadatosFoto
import com.duoc.aquaflow.ui.components.AccionBorradorFaena
import com.duoc.aquaflow.ui.components.AccionFaena
import com.duoc.aquaflow.ui.components.BarraFaena
import com.duoc.aquaflow.ui.components.EvidenciasGaleria
import com.duoc.aquaflow.ui.components.Guardando
import com.duoc.aquaflow.ui.components.ItemChecklist
import com.duoc.aquaflow.ui.components.SeccionFotos
import com.duoc.aquaflow.ui.theme.AquaAzulAccion
import com.duoc.aquaflow.ui.theme.AquaAzulAccionSuave
import com.duoc.aquaflow.ui.theme.AquaFlowTheme
import com.duoc.aquaflow.viewmodel.ChecklistViewModel
import kotlinx.coroutines.launch
import com.duoc.aquaflow.ui.theme.colorTema

@Composable
fun ChecklistScreen(
    ocupado: Boolean = false,
    errorExterno: String? = null,
    faenaId: String,
    checklistInicial: ChecklistFaena?,
    onGuardar: (ChecklistFaena) -> Unit,
    onGuardarBorrador: (ChecklistFaena) -> Unit,
    onVolver: () -> Unit,
    centroCultivo: String = "Centro sin asignar",
    supervisor: String = "",
    onBloqueo: ((String) -> Unit)? = null,
    mensaje: String? = null,
    vm: ChecklistViewModel = viewModel(key = "checklist-$faenaId"),
    editandoResumen: Boolean = false,
    soloEvidencia: Boolean = false,
    buzoTitular: String = "",
    buzoReserva: FichaBuzo? = null
) {
    val context = LocalContext.current
    LaunchedEffect(faenaId, vm, buzoReserva?.id) {
        vm.cargar(faenaId, checklistInicial)
        vm.asignarReserva(buzoReserva?.id)
    }
    val ui by vm.ui.collectAsState()
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { resultado ->
        val pendiente = vm.ui.value
        val uri = pendiente.pendiente?.let(Uri::parse)
        val guardada = resultado && pendiente.pendienteEquipoId != null && uri != null && EvidenciasFotos.existe(context, uri)
        if (!guardada && uri != null) EvidenciasFotos.descartar(context, uri)
        vm.terminarFoto(guardada, supervisor)
    }
    val tomarFoto: (String, Boolean) -> Unit = { itemId, reserva ->
        if (vm.ui.value.pendiente == null) {
            val uri = runCatching { EvidenciasFotos.crear(context) }.getOrNull()
            if (uri == null) {
                vm.errorCamara()
            } else {
                try {
                    vm.prepararFoto(itemId, uri.toString(), reserva)
                    cameraLauncher.launch(uri)
                } catch (_: Exception) {
                    EvidenciasFotos.descartar(context, uri)
                    vm.errorCamara()
                }
            }
        }
    }

    Guardando(ocupado)

    ChecklistScreenContent(
        ocupado = ocupado,
        error = errorExterno ?: ui.error,
        items = ui.items,
        fotos = ui.fotos,
        fotosPorEquipo = ui.fotosPorEquipo,
        metadatos = ui.metadatosPorFoto,
        buzoTitular = buzoTitular,
        buzoReserva = buzoReserva,
        fotosReserva = ui.fotosReservaPorEquipo.takeIf { ui.buzoReservaId == buzoReserva?.id }.orEmpty(),
        onBloqueo = onBloqueo,
        mensaje = mensaje,
        onEstadoCambiado = vm::cambiarEstado,
        onTomarFotoClick = { tomarFoto(it, false) },
        onTomarFotoReservaClick = { tomarFoto(it, true) },
        onQuitarFoto = vm::quitarFoto,
        onGuardarClick = {
            vm.guardar()?.let(onGuardar)
        },
        onGuardarBorradorClick = {
            onGuardarBorrador(vm.borrador())
        },
        onVolver = onVolver,
        centroCultivo = centroCultivo,
        editandoResumen = editandoResumen,
        soloEvidencia = soloEvidencia
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChecklistScreenContent(
    ocupado: Boolean,
    error: String?,
    items: List<ItemEquipamiento>,
    fotos: List<String>,
    fotosPorEquipo: Map<String, String>,
    onEstadoCambiado: (String, EstadoEquipo) -> Unit,
    onTomarFotoClick: (String) -> Unit,
    onQuitarFoto: (String) -> Unit,
    onGuardarClick: () -> Unit,
    onGuardarBorradorClick: () -> Unit,
    onVolver: () -> Unit,
    centroCultivo: String = "Centro sin asignar",
    metadatos: Map<String, MetadatosFoto> = emptyMap(),
    onBloqueo: ((String) -> Unit)? = null,
    mensaje: String? = null,
    editandoResumen: Boolean = false,
    soloEvidencia: Boolean = false,
    buzoTitular: String = "",
    buzoReserva: FichaBuzo? = null,
    fotosReserva: Map<String, String> = emptyMap(),
    onTomarFotoReservaClick: (String) -> Unit = {}
) {
    val editarFotos = !editandoResumen || soloEvidencia
    val lista = rememberLazyListState()
    val alcance = rememberCoroutineScope()
    val primerPendiente = items.indexOfFirst { equipo ->
        equipo.estado == EstadoEquipo.PENDIENTE || equipo.estado == EstadoEquipo.NO_CUMPLE ||
            fotosPorEquipo[equipo.id].isNullOrBlank() || (buzoReserva != null && fotosReserva[equipo.id].isNullOrBlank())
    }
    val checklist = ChecklistFaena(
        "validacion-ui", items, fotos, fotosPorEquipo = fotosPorEquipo, metadatosPorFoto = metadatos,
        buzoReservaId = buzoReserva?.id, fotosReservaPorEquipo = fotosReserva
    )
    val checklistCompletable = ReglasSecciones.checklistHabilitaContinuidad(checklist)
    Scaffold(
        topBar = {
            BarraFaena(
                titulo = if (soloEvidencia) "Evidencia fotográfica" else "Checklist de equipos",
                onVolver = onVolver,
                subtitulo = centroCultivo.ifBlank { "Centro sin asignar" },
                habilitada = !ocupado
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LazyColumn(
                state = lista,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                item { ProgresoChecklist() }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = colorTema(AquaAzulAccionSuave, MaterialTheme.colorScheme.primaryContainer),
                            contentColor = colorTema(AquaAzulAccion, MaterialTheme.colorScheme.onPrimaryContainer),
                            shape = RoundedCornerShape(9.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.padding(7.dp).size(18.dp))
                        }
                        Text(
                            "EQUIPOS CRÍTICOS DE BUCEO",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = colorTema(Color(0xFF334155), MaterialTheme.colorScheme.onSurface))
                        )
                    }
                }
                items(items, key = { it.id }) { item ->
                    val capturada = !fotosPorEquipo[item.id].isNullOrBlank()
                    Column {
                        ItemChecklist(
                            item = item,
                            fotoCapturada = capturada,
                            onEstadoCambiado = { nuevoEstado -> onEstadoCambiado(item.id, nuevoEstado) },
                            onTomarFoto = if (editarFotos && !ocupado) ({ onTomarFotoClick(item.id) }) else null,
                            mostrarEstados = !soloEvidencia,
                            buzoTitular = buzoTitular,
                            buzoReserva = buzoReserva?.nombre,
                            fotoReservaCapturada = !fotosReserva[item.id].isNullOrBlank(),
                            onTomarFotoReserva = if (editarFotos && !ocupado) ({ onTomarFotoReservaClick(item.id) }) else null
                        )
                        val pendiente = when (item.estado) {
                            EstadoEquipo.PENDIENTE -> "Confirma el estado de este equipo."
                            EstadoEquipo.NO_CUMPLE -> "Este equipo bloquea la continuidad."
                            else -> null
                        }
                        pendiente?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.estado == EstadoEquipo.NO_CUMPLE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                if (editarFotos) item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SeccionFotos(
                            cantidadFotos = items.count { !fotosPorEquipo[it.id].isNullOrBlank() } +
                                items.count { !fotosReserva[it.id].isNullOrBlank() },
                            totalFotos = items.size * if (buzoReserva == null) 1 else 2
                        )
                        EvidenciasGaleria(checklist, buzoTitular, buzoReserva, onQuitarFoto.takeUnless { ocupado })
                    }
                }
            }

            error?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
            val bloqueados = items.filter { it.estado == EstadoEquipo.NO_CUMPLE }
            if (bloqueados.isNotEmpty()) {
                val motivo = "Equipo crítico sin conformidad: ${bloqueados.joinToString { it.titulo }}."
                Text(
                    "Faena bloqueada. $motivo",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
                if (onBloqueo != null) TextButton(onClick = { onBloqueo(motivo) }, enabled = !ocupado) {
                    Text("Registrar intento bloqueado")
                }
            }

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val hayPendiente = !checklistCompletable && primerPendiente >= 0
                if (mensaje != null || hayPendiente) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                    ) {
                        Column {
                            mensaje?.let {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
                                        .semantics { liveRegion = LiveRegionMode.Polite },
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Text(it, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            if (hayPendiente) {
                                if (mensaje != null) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Surface(
                                    enabled = !ocupado,
                                    onClick = { alcance.launch { lista.animateScrollToItem(primerPendiente + 2) } },
                                    color = Color.Transparent,
                                    contentColor = if (ocupado) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Ir al primer equipo pendiente", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                                        Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                AccionFaena(
                    texto = if (editandoResumen) "Guardar cambios" else "Continuar a Salud",
                    enabled = !ocupado && checklistCompletable,
                    onClick = onGuardarClick
                )
                if (!editandoResumen) AccionBorradorFaena(
                    enabled = !ocupado,
                    onClick = onGuardarBorradorClick
                )
            }
        }
    }
}

@Composable
private fun ProgresoChecklist() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Surface(color = AquaAzulAccion, shape = CircleShape) {
                    Text("2", modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp), color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
                Text("FLUJO OPERATIVO DE FAENA", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                Text("Paso 2 de 5", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LinearProgressIndicator(progress = { 0.4f }, modifier = Modifier.fillMaxWidth(), trackColor = colorTema(Color(0xFFE5EAF0), MaterialTheme.colorScheme.surfaceVariant))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("2. INSPECCIÓN DE EQUIPOS", style = MaterialTheme.typography.labelSmall, color = colorTema(Color(0xFF334155), MaterialTheme.colorScheme.onSurface))
                Text("Sig: Encuesta Salud", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ChecklistScreenPreview() {
    AquaFlowTheme {
        ChecklistScreenContent(
            ocupado = false,
            error = null,
            items = listOf(
                ItemEquipamiento(
                    id = "1",
                    titulo = "Maleta de Suministro de Aire",
                    descripcion = "Verificación de manifold, válvulas de alivio, manómetro análogo y presurización de línea principal.",
                    categoria = "EQUIPO 01 • SUMINISTRO PRIMARIO",
                    badge = "FOTO OBLIGATORIA"
                ),
                ItemEquipamiento(
                    id = "2",
                    titulo = "Filtros del Compresor",
                    descripcion = "Test de CO/CO2 con tubo colorimétrico OK. Purgas automáticas drenadas y carbón activo.",
                    categoria = "EQUIPO 02 • COMPRESOR",
                    badge = "FOTO OBLIGATORIA"
                ),
                ItemEquipamiento(
                    id = "3",
                    titulo = "Aletas y Equipamiento Personal",
                    descripcion = "Prueba de tirantes de aletas, ensamble de hebillas y estanqueidad de traje seco/casco KMB.",
                    categoria = "EQUIPO 03 • INDIVIDUAL BUZO",
                    badge = "FOTO OBLIGATORIA"
                ),
                ItemEquipamiento(
                    id = "4",
                    titulo = "Dispositivo Census",
                    descripcion = "Consola de monitoreo de profundidad, velocidad de ascenso/descenso y telemetría conectada.",
                    categoria = "EQUIPO 04 • MONITOREO Y CONTROL",
                    badge = "FOTO OBLIGATORIA"
                )
            ),
            fotos = emptyList(),
            fotosPorEquipo = emptyMap(),
            onEstadoCambiado = { _, _ -> },
            onTomarFotoClick = {},
            onQuitarFoto = {},
            onGuardarClick = {},
            onGuardarBorradorClick = {},
            onVolver = {}
        )
    }
}
