package com.duoc.aquaflow.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.duoc.aquaflow.data.repository.ResultadoMeteorologia
import com.duoc.aquaflow.domain.Reglas
import com.duoc.aquaflow.model.CENTROS_MARITIMOS
import com.duoc.aquaflow.model.BuzosEjemplo
import com.duoc.aquaflow.model.FichaBuzo
import com.duoc.aquaflow.model.PreChequeo
import com.duoc.aquaflow.model.calcularEstadoDiarioBuzo
import com.duoc.aquaflow.ui.components.AccionBorradorFaena
import com.duoc.aquaflow.ui.components.AccionFaena
import com.duoc.aquaflow.ui.components.AquaPickerOption
import com.duoc.aquaflow.ui.components.AquaOptionPicker
import com.duoc.aquaflow.ui.components.AquaOptionPickerEnriquecido
import com.duoc.aquaflow.ui.components.AquaSectionCard
import com.duoc.aquaflow.ui.components.BarraFaena
import com.duoc.aquaflow.ui.components.CampoFecha
import com.duoc.aquaflow.ui.components.PieAccionesFaena
import com.duoc.aquaflow.ui.theme.AzulAccionOscura
import com.duoc.aquaflow.ui.theme.AquaAzulMedio
import com.duoc.aquaflow.ui.theme.AquaFlowTheme
import com.duoc.aquaflow.ui.theme.AquaGrisSuave
import com.duoc.aquaflow.ui.theme.AquaVerde
import com.duoc.aquaflow.ui.theme.FondoModal
import com.duoc.aquaflow.ui.theme.RojoSeleccionOscuro
import com.duoc.aquaflow.ui.theme.VerdeSeleccionOscuro
import com.duoc.aquaflow.viewmodel.FaenaUiState
import com.duoc.aquaflow.viewmodel.MeteorologiaUi
import com.duoc.aquaflow.ui.theme.colorTema

private const val TURNO_MAREA_PREDEFINIDO = "Mañana (08:30 - 14:30)"

private enum class CalendarioVigencia {
    EXAMEN, TEST_ESFUERZO, EXAMEN_EMERGENCIA, TEST_ESFUERZO_EMERGENCIA
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AperturaFaenaScreen(
    ui: FaenaUiState,
    onCambiar: (PreChequeo) -> Unit,
    onGuardar: () -> Unit,
    onRecuperar: () -> Unit,
    onContinuar: () -> Unit,
    onSalir: () -> Unit,
    meteorologia: MeteorologiaUi = MeteorologiaUi(),
    onActualizarMeteorologia: () -> Unit = {},
    onEditarImc: ((String) -> Unit)? = null,
    editandoResumen: Boolean = false
) {
    val focusManager = LocalFocusManager.current
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }
    var mostrarMenuAcciones by rememberSaveable { mutableStateOf(false) }
    var calendarioActivo by rememberSaveable { mutableStateOf<CalendarioVigencia?>(null) }
    BackHandler {
        if (!ui.ocupado) {
            focusManager.clearFocus()
            if (calendarioActivo != null) calendarioActivo = null else confirmarSalida = true
        }
    }
    var confirmarRecuperacion by rememberSaveable { mutableStateOf(false) }
    val apertura = ui.apertura

    val centrosIds = CENTROS_MARITIMOS.associate { it.nombre to it.id }
    val centroSeleccionado = CENTROS_MARITIMOS.firstOrNull { it.id == apertura.centroId }

    val buzos = BuzosEjemplo.todos
    val opcionesTecnico = buzos
        .filter { it.id != apertura.buzoEmergencia?.id }
        .map { buzo ->
            val estado = calcularEstadoDiarioBuzo(
                buzo = buzo,
                fecha = apertura.fecha,
                faenas = ui.faenasRegistradas,
                aperturaActualId = apertura.id
            )
            AquaPickerOption(
                id = buzo.id,
                title = buzo.nombre,
                detail = when {
                    ui.faenasCargando -> "Consultando el uso diario…"
                    ui.faenasError != null -> "No se pudo comprobar el límite diario."
                    else -> estado.detalleDiario
                },
                enabled = !ui.faenasCargando && ui.faenasError == null && !estado.bloqueado
            )
        }
    val bloqueoEsfuerzo = Reglas.bloqueoTestEsfuerzo(apertura)

    if (confirmarRecuperacion) {
        AlertDialog(
            onDismissRequest = { confirmarRecuperacion = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = { Icon(Icons.Filled.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Recuperar última apertura") },
            text = { Text("La apertura guardada reemplazará los datos en pantalla. Cancela si necesitas guardar primero los cambios actuales.") },
            confirmButton = {
                DesactivarOscurecimientoNativo()
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = {
                            confirmarRecuperacion = false
                            onRecuperar()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Recuperar apertura") }
                    OutlinedButton(
                        onClick = { confirmarRecuperacion = false },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Cancelar") }
                }
            }
        )
    }

    if (confirmarSalida) {
        val colores = MaterialTheme.colorScheme
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            containerColor = colores.surface,
            title = { Text("¿Salir de la apertura?") },
            text = { Text("Si sales ahora, perderás los cambios sin guardar. El borrador que ya guardaste se conservará.") },
            confirmButton = {
                DesactivarOscurecimientoNativo()
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { confirmarSalida = false },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Seguir editando", textAlign = TextAlign.Center)
                    }
                    OutlinedButton(
                        onClick = {
                            confirmarSalida = false
                            onSalir()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colores.error),
                        border = BorderStroke(1.dp, colores.error.copy(alpha = 0.55f))
                    ) {
                        Text("Salir sin guardar", textAlign = TextAlign.Center)
                    }
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.drawWithContent {
            drawContent()
            if (confirmarSalida || confirmarRecuperacion) drawRect(FondoModal)
        },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BarraFaena(
                titulo = "Apertura de faena",
                subtitulo = apertura.centroCultivo.ifBlank { "Centro sin asignar" },
                habilitada = !ui.ocupado,
                onVolver = {
                    focusManager.clearFocus()
                    confirmarSalida = true
                },
                acciones = {
                    if (!editandoResumen) Box(Modifier.padding(end = 8.dp)) {
                        val colores = MaterialTheme.colorScheme
                        IconButton(
                            onClick = {
                                focusManager.clearFocus()
                                mostrarMenuAcciones = true
                            },
                            enabled = !ui.ocupado,
                            modifier = Modifier.size(48.dp),
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = if (mostrarMenuAcciones) colores.primary else colores.primaryContainer,
                                contentColor = if (mostrarMenuAcciones) colores.onPrimary else colores.primary
                            )
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Opciones de apertura")
                        }
                        MaterialTheme(
                            colorScheme = colores.copy(surfaceContainer = colores.surface),
                            shapes = MaterialTheme.shapes.copy(extraSmall = MaterialTheme.shapes.medium)
                        ) {
                            DropdownMenu(
                                expanded = mostrarMenuAcciones,
                                onDismissRequest = { mostrarMenuAcciones = false },
                                modifier = Modifier.widthIn(max = 280.dp),
                                offset = DpOffset(0.dp, 6.dp)
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text("Recuperar última apertura", style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                "Usar como base para esta faena",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colores.onSurfaceVariant
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = colores.primaryContainer,
                                            contentColor = colores.primary
                                        ) {
                                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.padding(8.dp).size(20.dp))
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 64.dp),
                                    onClick = {
                                        mostrarMenuAcciones = false
                                        confirmarRecuperacion = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            PieAccionesFaena {
                ui.error?.let {
                    Text(
                        it,
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
                ui.mensaje?.let {
                    Text(
                        it,
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
                if (ui.ocupado) Text("Procesando apertura…", style = MaterialTheme.typography.bodySmall)
                AccionFaena(
                    texto = if (editandoResumen) "Guardar cambios" else if (ui.checklist == null) "Continuar al Checklist" else "Revisar checklist",
                    onClick = {
                        focusManager.clearFocus()
                        onContinuar()
                    },
                    enabled = !ui.ocupado && apertura.id.isNotBlank() && bloqueoEsfuerzo == null
                )
                bloqueoEsfuerzo?.let {
                    TextButton(
                        onClick = {
                            focusManager.clearFocus()
                            onContinuar()
                        },
                        enabled = !ui.ocupado
                    ) {
                        Text("Registrar intento bloqueado")
                    }
                }
                if (!editandoResumen) AccionBorradorFaena(
                    onClick = {
                        focusManager.clearFocus()
                        onGuardar()
                    },
                    enabled = !ui.ocupado && apertura.id.isNotBlank()
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProgresoApertura()
            AquaSectionCard(
                title = "Datos Operativos de Faena",
                subtitle = if (editandoResumen) "El centro y el buzo se conservan para mantener sus registros asociados." else null
            ) {
                AquaOptionPicker(
                    label = "Centro de Cultivo",
                    title = "Selecciona un centro",
                    value = apertura.centroCultivo,
                    placeholder = "Selecciona un centro",
                    modifier = Modifier.testTag("centro-selector"),
                    enabled = !ui.ocupado && !editandoResumen,
                    options = centrosIds.keys.toList(),
                    onSelected = { nombre ->
                        focusManager.clearFocus()
                        val id = centrosIds.getValue(nombre)
                        onCambiar(
                            apertura.copy(
                                centroCultivo = nombre,
                                centroId = id,
                                condicionesListas = apertura.condicionesListas && apertura.centroId == id
                            )
                        )
                    }
                )
                BoxWithConstraints {
                    if (maxWidth < 520.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OperationalValueField(
                                icon = Icons.Filled.DateRange,
                                label = "Fecha de Faena",
                                value = apertura.fecha
                            )
                            OperationalValueField(
                                icon = Icons.Filled.AccessTime,
                                label = "Turno de Marea",
                                value = TURNO_MAREA_PREDEFINIDO
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OperationalValueField(
                                modifier = Modifier.weight(2f),
                                icon = Icons.Filled.DateRange,
                                label = "Fecha de Faena",
                                value = apertura.fecha
                            )
                            OperationalValueField(
                                modifier = Modifier.weight(3f),
                                icon = Icons.Filled.AccessTime,
                                label = "Turno de Marea",
                                value = TURNO_MAREA_PREDEFINIDO
                            )
                        }
                    }
                }
            }
            WeatherConditionsCard(
                meteorologia = meteorologia.takeIf { it.centro == centroSeleccionado }
                    ?: MeteorologiaUi(centro = centroSeleccionado, cargando = centroSeleccionado != null),
                onActualizar = onActualizarMeteorologia.takeUnless { editandoResumen },
                condicionesListas = apertura.condicionesListas,
                onCondicionesListasChange = {
                    focusManager.clearFocus()
                    onCambiar(apertura.copy(condicionesListas = it))
                }
            )
            TarjetaBuzo(
                titulo = "Buzo técnico asignado",
                ficha = apertura.fichaBuzo,
                opciones = opcionesTecnico,
                permiteAsignar = !editandoResumen,
                ocupado = ui.ocupado,
                fechaFaena = apertura.fecha,
                calendarioActivo = calendarioActivo,
                onCalendario = { calendarioActivo = it },
                imcTexto = ui.imcTexto,
                onEditarImc = onEditarImc,
                onSeleccionar = { opcion ->
                    focusManager.clearFocus()
                    val buzo = buzos.first { it.id == opcion.id }
                    val mismoBuzo = apertura.buzoAsignado == opcion.title &&
                        apertura.buzoId in listOf("", "LEGACY-BUZO", buzo.id)
                    if (mismoBuzo) {
                        if (apertura.buzoId != buzo.id || apertura.categoria != buzo.categoria) {
                            onCambiar(apertura.copy(buzoId = buzo.id, categoria = buzo.categoria))
                        }
                    } else {
                        calendarioActivo = null
                        onCambiar(apertura.conFichaBuzo(FichaBuzo(
                            id = buzo.id,
                            nombre = buzo.nombre,
                            categoria = buzo.categoria
                        )))
                    }
                },
                onCambiarFicha = { onCambiar(apertura.conFichaBuzo(it)) }
            )
            val emergencia = apertura.buzoEmergencia
            var imcEmergencia by rememberSaveable(apertura.id, emergencia?.id) { mutableStateOf<String?>(null) }
            TarjetaBuzo(
                titulo = "Buzo de emergencia",
                ficha = emergencia ?: FichaBuzo(),
                opciones = buzos
                    .filter { it.id != apertura.buzoId }
                    .map { buzo ->
                        AquaPickerOption(
                            id = buzo.id,
                            title = buzo.nombre,
                            detail = buzo.categoria.etiqueta
                        )
                    },
                permiteAsignar = true,
                ocupado = ui.ocupado,
                fechaFaena = apertura.fecha,
                calendarioActivo = calendarioActivo,
                onCalendario = { calendarioActivo = it },
                imcTexto = imcEmergencia,
                onEditarImc = { texto ->
                    if (emergencia != null && texto.matches(Regex("[0-9]{0,3}([.,][0-9]{0,2})?"))) {
                        imcEmergencia = texto
                        val valor = texto.replace(',', '.').toDoubleOrNull() ?: 0.0
                        onCambiar(apertura.copy(buzoEmergencia = emergencia.copy(imc = valor)))
                    }
                },
                onSeleccionar = { opcion ->
                    focusManager.clearFocus()
                    val buzo = buzos.first { it.id == opcion.id }
                    if (buzo.id != emergencia?.id) {
                        calendarioActivo = null
                        onCambiar(apertura.copy(
                            buzoEmergencia = FichaBuzo(
                                id = buzo.id,
                                nombre = buzo.nombre,
                                categoria = buzo.categoria
                            ),
                            buzoEmergenciaDisponible = null
                        ))
                    }
                },
                onCambiarFicha = { onCambiar(apertura.copy(buzoEmergencia = it)) },
                onQuitar = {
                    focusManager.clearFocus()
                    calendarioActivo = null
                    onCambiar(apertura.copy(buzoEmergencia = null, buzoEmergenciaDisponible = null))
                }
            )
            AquaSectionCard(title = "Condiciones Iniciales", subtitle = "Confirma cada condición antes de continuar") {
                CondicionSiNoRow(
                    texto = "Embarcación o plataforma de apoyo lista",
                    respuesta = apertura.embarcacionLista,
                    testTag = "embarcacion",
                    onCambiar = {
                        focusManager.clearFocus()
                        onCambiar(apertura.copy(embarcacionLista = it))
                    }
                )
                CondicionSiNoRow(
                    texto = "Buzo de emergencia disponible y apto",
                    respuesta = apertura.buzoEmergenciaDisponible,
                    testTag = "buzo-emergencia",
                    onCambiar = {
                        focusManager.clearFocus()
                        onCambiar(apertura.copy(buzoEmergenciaDisponible = it))
                    }
                )
                CondicionSiNoRow(
                    texto = "Comunicaciones y respuesta de emergencia operativas",
                    respuesta = apertura.comunicacionesOperativas,
                    testTag = "comunicaciones",
                    onCambiar = {
                        focusManager.clearFocus()
                        onCambiar(apertura.copy(comunicacionesOperativas = it))
                    }
                )
            }
        }
    }
}

@Composable
private fun TarjetaBuzo(
    titulo: String,
    ficha: FichaBuzo,
    opciones: List<AquaPickerOption>,
    permiteAsignar: Boolean,
    ocupado: Boolean,
    fechaFaena: String,
    calendarioActivo: CalendarioVigencia?,
    onCalendario: (CalendarioVigencia?) -> Unit,
    imcTexto: String?,
    onEditarImc: ((String) -> Unit)?,
    onSeleccionar: (AquaPickerOption) -> Unit,
    onCambiarFicha: (FichaBuzo) -> Unit,
    onQuitar: (() -> Unit)? = null
) {
    val focusManager = LocalFocusManager.current
    val emergencia = onQuitar != null
    val sufijo = if (emergencia) "-emergencia" else ""
    val examen = if (emergencia) CalendarioVigencia.EXAMEN_EMERGENCIA else CalendarioVigencia.EXAMEN
    val testEsfuerzo = if (emergencia) CalendarioVigencia.TEST_ESFUERZO_EMERGENCIA else CalendarioVigencia.TEST_ESFUERZO
    val bloqueoEsfuerzo = Reglas.bloqueoTestEsfuerzo(ficha, fechaFaena)
    val seleccion = if (emergencia) "Selecciona un buzo de emergencia" else "Selecciona un buzo"
    AquaSectionCard(
        title = titulo,
        subtitle = ficha.nombre.ifBlank { "Sin asignar" },
        collapsible = true,
        initiallyExpanded = !emergencia
    ) {
        AquaOptionPickerEnriquecido(
            title = seleccion,
            value = ficha.nombre,
            placeholder = seleccion,
            modifier = Modifier.testTag("buzo-selector$sufijo"),
            enabled = !ocupado && permiteAsignar,
            options = opciones,
            onSelected = onSeleccionar
        )
        if (emergencia && ficha.id.isBlank()) return@AquaSectionCard

        Text("Ficha de salud del buzo", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = ficha.edad.takeIf { it > 0 }?.toString().orEmpty(),
                onValueChange = { valor ->
                    onCambiarFicha(ficha.copy(edad = valor.filter(Char::isDigit).take(2).toIntOrNull() ?: 0))
                },
                label = { Text("Edad") },
                enabled = !ocupado,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = imcTexto ?: ficha.imc.takeIf { it > 0 }?.toString().orEmpty(),
                onValueChange = { valor ->
                    if (onEditarImc != null) onEditarImc(valor)
                    else onCambiarFicha(ficha.copy(imc = valor.replace(',', '.').toDoubleOrNull() ?: 0.0))
                },
                label = { Text("IMC") },
                enabled = !ocupado,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.weight(1f)
            )
        }
        CondicionSiNoRow(
            texto = "Examen preocupacional vigente",
            respuesta = ficha.examenPreocupacionalVigente,
            testTag = "examen-preocupacional$sufijo",
            onCambiar = { vigente ->
                focusManager.clearFocus()
                if (!vigente && calendarioActivo == examen) onCalendario(null)
                onCambiarFicha(ficha.copy(examenPreocupacionalVigente = vigente))
            }
        )
        if (ficha.examenPreocupacionalVigente != false) {
            CampoFecha(
                etiqueta = "Vigencia examen",
                fecha = ficha.vigenciaExamenPreocupacional,
                desplegado = calendarioActivo == examen,
                habilitado = !ocupado,
                soloDesdeHoy = true,
                onAlternar = {
                    focusManager.clearFocus()
                    onCalendario(examen.takeUnless { it == calendarioActivo })
                },
                onFechaSeleccionada = {
                    onCalendario(null)
                    onCambiarFicha(ficha.copy(vigenciaExamenPreocupacional = it))
                }
            )
        }
        OutlinedTextField(
            value = ficha.puntajeCalbuco?.toString().orEmpty(),
            onValueChange = { valor ->
                onCambiarFicha(ficha.copy(puntajeCalbuco = valor.filter(Char::isDigit).take(3).toIntOrNull()))
            },
            label = { Text("Puntaje Calbuco") },
            enabled = !ocupado,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth()
        )
        CondicionSiNoRow(
            texto = "Test de esfuerzo vigente",
            respuesta = ficha.testEsfuerzoVigente,
            testTag = "test-esfuerzo$sufijo",
            onCambiar = { vigente ->
                focusManager.clearFocus()
                if (!vigente && calendarioActivo == testEsfuerzo) onCalendario(null)
                onCambiarFicha(ficha.copy(testEsfuerzoVigente = vigente))
            }
        )
        if (ficha.testEsfuerzoVigente != false) {
            CampoFecha(
                etiqueta = "Vigencia test de esfuerzo",
                fecha = ficha.vigenciaTestEsfuerzo,
                desplegado = calendarioActivo == testEsfuerzo,
                habilitado = !ocupado,
                soloDesdeHoy = true,
                onAlternar = {
                    focusManager.clearFocus()
                    onCalendario(testEsfuerzo.takeUnless { it == calendarioActivo })
                },
                onFechaSeleccionada = {
                    onCalendario(null)
                    onCambiarFicha(ficha.copy(vigenciaTestEsfuerzo = it))
                }
            )
        }
        bloqueoEsfuerzo?.let {
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(10.dp)) {
                Text(
                    it,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (onQuitar != null) {
            TextButton(onClick = onQuitar, enabled = !ocupado) { Text("Quitar buzo de emergencia") }
        }
    }
}

@Composable
private fun ProgresoApertura() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Apertura y buceo", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text("Paso 1 de 5", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            LinearProgressIndicator(progress = { 0.2f }, modifier = Modifier.fillMaxWidth(),
                color = colorTema(MaterialTheme.colorScheme.primary, AzulAccionOscura),
                trackColor = MaterialTheme.colorScheme.surfaceVariant)
            Text("Siguiente: Inspección de equipos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WeatherConditionsCard(
    meteorologia: MeteorologiaUi,
    onActualizar: (() -> Unit)?,
    condicionesListas: Boolean,
    onCondicionesListasChange: (Boolean) -> Unit
) {
    val colores = MaterialTheme.colorScheme
    val centro = meteorologia.centro
    val resultado = meteorologia.resultado
    val datos = (resultado as? ResultadoMeteorologia.Disponible)?.condiciones
    var mostrarDetalles by rememberSaveable(centro?.id) { mutableStateOf(false) }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = colores.surface)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = MaterialTheme.shapes.small, color = colores.primaryContainer, contentColor = colores.onPrimaryContainer) {
                    Icon(Icons.Default.Waves, contentDescription = null, modifier = Modifier.padding(9.dp).size(20.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Meteorología marítima", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Text("Datos de referencia · Open-Meteo", style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
                }
            }

            if (centro == null) {
                Text("Selecciona un centro para consultar las condiciones.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(centro.sector, style = MaterialTheme.typography.labelLarge)
                when {
                    meteorologia.cargando -> {
                        Text("Consultando condiciones marítimas…", style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    datos != null -> {
                        Surface(color = colores.background, shape = MaterialTheme.shapes.small) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Oleaje: ${medidaMaritima(datos.alturaOla, "m")}", style = MaterialTheme.typography.titleSmall)
                                Text("Período: ${medidaMaritima(datos.periodoOla, "s")}", style = MaterialTheme.typography.bodyMedium)
                                Text("Dirección: ${medidaMaritima(datos.direccionOla, "°")}", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Temperatura superficial: ${medidaMaritima(datos.temperaturaSuperficial, "°C")}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    resultado is ResultadoMeteorologia.SinConexion -> Text(
                        "Sin conexión. Puedes registrar la verificación en terreno.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    resultado is ResultadoMeteorologia.Error -> Text(
                        resultado.mensaje, color = colores.error, style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (!meteorologia.cargando) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onActualizar != null) FilledTonalButton(
                            onClick = onActualizar,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colores.primaryContainer,
                                contentColor = colores.onPrimaryContainer
                            )
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (datos != null) "Actualizar pronóstico" else "Reintentar consulta",
                                textAlign = TextAlign.Center
                            )
                        }
                        if (datos != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small,
                                color = colores.secondaryContainer,
                                border = BorderStroke(1.dp, colores.outlineVariant)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth()
                                            .toggleable(mostrarDetalles, role = Role.Button, onValueChange = { mostrarDetalles = it })
                                            .semantics { stateDescription = if (mostrarDetalles) "Expandida" else "Contraída" }
                                            .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Ver detalles del modelo", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                                        Icon(
                                            Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            tint = colores.primary,
                                            modifier = Modifier.size(20.dp).rotate(if (mostrarDetalles) 180f else 0f)
                                        )
                                    }
                                    if (mostrarDetalles) {
                                        HorizontalDivider(color = colores.outlineVariant)
                                        Column(
                                            Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                java.lang.String.format(
                                                    java.util.Locale.ROOT,
                                                    "Punto del modelo: %.2f°, %.2f°",
                                                    datos.latitudModelo,
                                                    datos.longitudModelo
                                                ),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text("Hora del modelo: ${fechaMaritima(datos.horaModelo)}", style = MaterialTheme.typography.bodySmall)
                                            Text("Consulta: ${fechaMaritima(datos.consultadaEn)}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colores.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(if (condicionesListas) colores.tertiaryContainer else colores.background)
                    .toggleable(value = condicionesListas, role = Role.Checkbox, onValueChange = onCondicionesListasChange)
                    .testTag("weather-manual-confirmation")
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = condicionesListas,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = AquaVerde, uncheckedColor = colores.onSurfaceVariant)
                )
                Text("Verifiqué las condiciones en terreno", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private fun medidaMaritima(valor: Double?, unidad: String): String =
    valor?.let { java.text.NumberFormat.getNumberInstance(java.util.Locale("es", "CL")).format(it) + " " + unidad }
        ?: "Sin datos"

private fun fechaMaritima(fecha: Long): String =
    java.text.SimpleDateFormat("dd/MM/yyyy HH:mm z", java.util.Locale("es", "CL")).apply {
        timeZone = java.util.TimeZone.getTimeZone("America/Santiago")
    }.format(java.util.Date(fecha))

@Composable
private fun OperationalValueField(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = colorTema(AquaGrisSuave, MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = colorTema(AquaAzulMedio, MaterialTheme.colorScheme.onSurfaceVariant), modifier = Modifier.size(18.dp))
                Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CondicionSiNoRow(
    texto: String,
    respuesta: Boolean?,
    testTag: String,
    onCambiar: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(texto, style = MaterialTheme.typography.bodyMedium)
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CondicionChoice(
                texto = "Sí",
                seleccionada = respuesta == true,
                positiva = true,
                testTag = "$testTag-si",
                modifier = Modifier.weight(1f),
                onClick = { onCambiar(true) }
            )
            CondicionChoice(
                texto = "No",
                seleccionada = respuesta == false,
                positiva = false,
                testTag = "$testTag-no",
                modifier = Modifier.weight(1f),
                onClick = { onCambiar(false) }
            )
        }
    }
}

@Composable
private fun CondicionChoice(
    texto: String,
    seleccionada: Boolean,
    positiva: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val afirmativaSeleccionada = seleccionada && positiva
    val negativaSeleccionada = seleccionada && !positiva
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .selectable(
                selected = seleccionada,
                onClick = onClick,
                role = Role.RadioButton
            )
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = when {
            afirmativaSeleccionada -> colorTema(AquaVerde, VerdeSeleccionOscuro)
            negativaSeleccionada -> colorTema(MaterialTheme.colorScheme.error, RojoSeleccionOscuro)
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        contentColor = when {
            afirmativaSeleccionada -> colorTema(MaterialTheme.colorScheme.onTertiary, Color.White)
            negativaSeleccionada -> colorTema(MaterialTheme.colorScheme.onError, Color(0xFFFFF4F5))
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = if (seleccionada && !positiva) CardDefaults.outlinedCardBorder() else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (positiva) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Text(texto, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun DesactivarOscurecimientoNativo() {
    val ventana = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect { ventana?.setDimAmount(0f) }
}

@Preview(showBackground = true)
@Composable
fun AperturaFaenaScreenPreview() {
    AquaFlowTheme {
        AperturaFaenaScreen(
            ui = FaenaUiState(
                apertura = PreChequeo(
                    centroCultivo = "Centro Demo Nébula",
                    fecha = "20/10/2026",
                    hora = "09:30",
                    buzoAsignado = "Buzo Demo Bravo",
                    supervisorACargo = "Carlos Supervisor",
                    condicionesListas = true,
                    embarcacionLista = true,
                    comunicacionesOperativas = true
                )
            ),
            onCambiar = {},
            onGuardar = {},
            onRecuperar = {},
            onContinuar = {},
            onSalir = {}
        )
    }
}
