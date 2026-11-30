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
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.aquaflow.data.local.EvidenciasFotos
import com.duoc.aquaflow.domain.ReglasSecciones
import com.duoc.aquaflow.model.ChecklistFaena
import com.duoc.aquaflow.model.EstadoEquipo
import com.duoc.aquaflow.model.ItemEquipamiento
import com.duoc.aquaflow.model.MetadatosFoto
import com.duoc.aquaflow.ui.components.BarraFaena
import com.duoc.aquaflow.ui.components.EvidenciasGaleria
import com.duoc.aquaflow.ui.components.Guardando
import com.duoc.aquaflow.ui.components.ItemChecklist
import com.duoc.aquaflow.ui.components.SeccionFotos
import com.duoc.aquaflow.ui.components.VisorEvidencia
import com.duoc.aquaflow.ui.theme.AquaAzulAccion
import com.duoc.aquaflow.ui.theme.AquaAzulAccionSuave
import com.duoc.aquaflow.ui.theme.AquaFlowTheme
import com.duoc.aquaflow.ui.theme.AquaGrisSuave
import com.duoc.aquaflow.ui.theme.AquaRojoEstado
import com.duoc.aquaflow.ui.theme.AquaTextoSecundario
import com.duoc.aquaflow.viewmodel.ChecklistViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    vm: ChecklistViewModel = viewModel(key = "checklist-$faenaId")
) {
    val context = LocalContext.current
    var referencias by remember(context) { mutableStateOf(EvidenciasFotos.referencias(context)) }
    LaunchedEffect(faenaId, vm) {
        vm.cargar(faenaId, checklistInicial)
        vm.aplicarReferencias(referencias)
    }
    val ui by vm.ui.collectAsState()

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { resultado ->
        val uri = vm.ui.value.pendiente?.let(Uri::parse)
        val guardada = resultado && uri != null && EvidenciasFotos.existe(context, uri)
        if (!guardada && uri != null) EvidenciasFotos.descartar(context, uri)
        val patron = vm.ui.value.pendienteEquipoId?.let(referencias::get)
        vm.terminarFoto(guardada, supervisor, patron)
    }
    val scope = rememberCoroutineScope()
    var equipoReferencia by rememberSaveable(faenaId) { mutableStateOf<String?>(null) }
    var referenciaAmpliada by rememberSaveable(faenaId) { mutableStateOf<String?>(null) }
    var importando by remember { mutableStateOf(false) }
    val importarReferencia = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { origen ->
        val equipo = equipoReferencia
        equipoReferencia = null
        if (origen != null && equipo != null) {
            importando = true
            scope.launch {
                try {
                    val copia = withContext(Dispatchers.IO) { EvidenciasFotos.registrarReferencia(context, equipo, origen) }
                    referencias = referencias + (equipo to copia)
                    vm.ui.value.fotosPorEquipo[equipo]?.let { vm.referencia(it, copia) }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    vm.errorReferencia()
                } finally {
                    importando = false
                }
            }
        }
    }
    val elegirEquipo: (String) -> Unit = { equipo ->
        equipoReferencia = equipo
        importarReferencia.launch("image/*")
    }
    referenciaAmpliada?.let { VisorEvidencia("Referencia del equipo", it) { referenciaAmpliada = null } }

    Guardando(ocupado)

    ChecklistScreenContent(
        ocupado = ocupado || importando,
        error = errorExterno ?: ui.error,
        items = ui.items,
        fotos = ui.fotos,
        fotosPorEquipo = ui.fotosPorEquipo,
        metadatos = ui.metadatosPorFoto,
        onElegirReferencia = { foto ->
            ui.fotosPorEquipo.entries.firstOrNull { it.value == foto }?.key?.let(elegirEquipo)
        },
        referenciasPorEquipo = referencias,
        onElegirReferenciaEquipo = elegirEquipo,
        onVerReferencia = { referenciaAmpliada = it },
        onComparar = vm::comparar,
        onBloqueo = onBloqueo,
        mensaje = mensaje,
        onEstadoCambiado = vm::cambiarEstado,
        onTomarFotoClick = { itemId ->
            if (ui.pendiente == null) {
                try {
                    val uri = EvidenciasFotos.crear(context)
                    vm.prepararFoto(itemId, uri.toString())
                    cameraLauncher.launch(uri)
                } catch (_: Exception) {
                    vm.ui.value.pendiente?.let { EvidenciasFotos.descartar(context, Uri.parse(it)) }
                    vm.errorCamara()
                }
            }
        },
        onQuitarFoto = vm::quitarReferencia,
        onGuardarClick = {
            vm.guardar()?.let(onGuardar)
        },
        onGuardarBorradorClick = {
            onGuardarBorrador(vm.borrador())
        },
        onVolver = onVolver,
        centroCultivo = centroCultivo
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
    onElegirReferencia: ((String) -> Unit)? = null,
    onComparar: ((String, Boolean) -> Unit)? = null,
    referenciasPorEquipo: Map<String, String> = emptyMap(),
    onElegirReferenciaEquipo: ((String) -> Unit)? = null,
    onVerReferencia: ((String) -> Unit)? = null,
    onBloqueo: ((String) -> Unit)? = null,
    mensaje: String? = null
) {
    val lista = rememberLazyListState()
    val alcance = rememberCoroutineScope()
    val primerPendiente = items.indexOfFirst { equipo ->
        (equipo.estado == EstadoEquipo.PENDIENTE || equipo.estado == EstadoEquipo.NO_CUMPLE) || fotosPorEquipo[equipo.id].isNullOrBlank()
    }
    val checklistCompletable = ReglasSecciones.checklistHabilitaContinuidad(
        ChecklistFaena("validacion-ui", items, fotos, fotosPorEquipo = fotosPorEquipo)
    )
    Scaffold(
        topBar = {
            BarraFaena(
                titulo = "Checklist de equipos",
                onVolver = onVolver,
                subtitulo = centroCultivo.ifBlank { "Centro sin asignar" },
                habilitada = !ocupado
            )
        },
        containerColor = AquaGrisSuave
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
                        Surface(color = AquaAzulAccionSuave, shape = RoundedCornerShape(9.dp)) {
                            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.padding(7.dp).size(18.dp), tint = AquaAzulAccion)
                        }
                        Text(
                            "EQUIPOS CRÍTICOS DE BUCEO",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = Color(0xFF334155))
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
                            onTomarFoto = { onTomarFotoClick(item.id) }
                        )
                        val pendiente = when (item.estado) {
                            EstadoEquipo.PENDIENTE -> "Confirma el estado de este equipo."
                            EstadoEquipo.NO_CUMPLE -> "Este equipo bloquea la continuidad."
                            else -> if (!capturada) "Agrega la foto de este equipo." else null
                        }
                        pendiente?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.estado == EstadoEquipo.NO_CUMPLE) AquaRojoEstado else AquaTextoSecundario,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        if (!capturada && onElegirReferenciaEquipo != null) {
                            val patron = referenciasPorEquipo[item.id]
                            Row {
                                TextButton(onClick = { onElegirReferenciaEquipo(item.id) }, enabled = !ocupado) {
                                    Text(if (patron == null) "Registrar referencia" else "Cambiar referencia")
                                }
                                if (patron != null && onVerReferencia != null) {
                                    TextButton(onClick = { onVerReferencia(patron) }) { Text("Ampliar referencia") }
                                }
                            }
                        }
                    }
                }

                item {
                    val nombresPorFoto = items.mapNotNull { item ->
                        fotosPorEquipo[item.id]?.let { referencia -> referencia to item.titulo }
                    }.toMap()
                    val categoriasPorFoto = items.mapNotNull { item ->
                        fotosPorEquipo[item.id]?.let { referencia -> referencia to item.categoria }
                    }.toMap()
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SeccionFotos(
                            cantidadFotos = fotosPorEquipo.size,
                            totalEquipos = items.size
                        )
                        EvidenciasGaleria(
                            fotos = fotos,
                            nombresPorFoto = nombresPorFoto,
                            categoriasPorFoto = categoriasPorFoto,
                            onQuitar = onQuitarFoto.takeUnless { ocupado },
                            metadatos = metadatos,
                            onElegirReferencia = onElegirReferencia.takeUnless { ocupado },
                            onComparar = onComparar.takeUnless { ocupado }
                        )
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
            mensaje?.let { Text(it) }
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

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!checklistCompletable && primerPendiente >= 0) {
                    TextButton(enabled = !ocupado, onClick = {
                        alcance.launch { lista.animateScrollToItem(primerPendiente + 2) }
                    }) { Text("Ir al primer equipo pendiente") }
                }
                Button(
                    enabled = !ocupado && checklistCompletable,
                    onClick = onGuardarClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AquaAzulAccion)
                ) {
                    Text(
                        text = "Continuar a Salud",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    )
                }
                OutlinedButton(
                    enabled = !ocupado,
                    onClick = onGuardarBorradorClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AquaAzulAccion),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AquaAzulAccion)
                ) {
                    Text("Guardar Borrador")
                }
            }
        }
    }
}

@Composable
private fun ProgresoChecklist() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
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
            LinearProgressIndicator(progress = { 0.4f }, modifier = Modifier.fillMaxWidth(), color = AquaAzulAccion, trackColor = Color(0xFFE5EAF0))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("2. INSPECCIÓN DE EQUIPOS", style = MaterialTheme.typography.labelSmall, color = Color(0xFF334155))
                Text("Sig: Encuesta Salud", style = MaterialTheme.typography.labelSmall, color = AquaTextoSecundario)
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
