package com.duoc.aquaflow.ui.screens.historial

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import com.duoc.aquaflow.domain.CategoriaHistorial
import com.duoc.aquaflow.domain.HistorialFiltro
import com.duoc.aquaflow.model.EstadoFaena
import com.duoc.aquaflow.model.EstadoDiarioBuzo
import com.duoc.aquaflow.model.HistorialItem
import com.duoc.aquaflow.model.ResultadoFaena
import com.duoc.aquaflow.model.Rol
import com.duoc.aquaflow.ui.components.BarraFaena
import com.duoc.aquaflow.ui.navigation.MainBottomBar
import com.duoc.aquaflow.ui.navigation.Tab
import com.duoc.aquaflow.ui.theme.AquaAmbarEstado
import com.duoc.aquaflow.ui.theme.AquaAzul
import com.duoc.aquaflow.ui.theme.AquaAzulAccion
import com.duoc.aquaflow.ui.theme.AquaAzulAccionSuave
import com.duoc.aquaflow.ui.theme.AquaFlowTheme
import com.duoc.aquaflow.ui.theme.AquaGrisSuave
import com.duoc.aquaflow.ui.theme.AquaRojoEstado
import com.duoc.aquaflow.ui.theme.AquaTextoSecundario
import com.duoc.aquaflow.ui.theme.AquaVerdeEstado
import com.duoc.aquaflow.viewmodel.HistorialUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val HistorialAzulNoche = AquaAzul
private val HistorialAzul = AquaAzulAccion
private val HistorialFondo = AquaGrisSuave
private val HistorialTexto = Color(0xFF172033)
private val HistorialSecundario = AquaTextoSecundario

private data class EstiloTarjetaFaena(
    val etiqueta: String,
    val color: Color,
    val suave: Color,
    val mensajeOperativo: String?,
    val textoBoton: String,
    val iconoBoton: ImageVector,
    val botonPrimario: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialScreen(
    state: HistorialUiState,
    tabs: List<Tab>,
    rol: Rol,
    onTexto: (String) -> Unit,
    onFecha: (String) -> Unit = {},
    onCategoria: (CategoriaHistorial) -> Unit,
    onLimpiar: () -> Unit,
    onReintentar: () -> Unit,
    onDetalle: (String) -> Unit,
    onTab: (Tab) -> Unit,
    onCierresRecibidos: (() -> Unit)? = null
) {
    val filtro = state.filtro
    var mostrarCalendario by remember { mutableStateOf(false) }
    var mostrarBuzos by rememberSaveable { mutableStateOf(false) }

    val fuenteOperaciones = state.todasFaenas.ifEmpty { state.faenas }
    val operacionesActivas = remember(fuenteOperaciones) {
        fuenteOperaciones.filter {
            it.estado == EstadoFaena.AUTORIZADA || it.estado == EstadoFaena.EN_EJECUCION
        }
    }
    val autorizadasPendientes = remember(fuenteOperaciones) {
        fuenteOperaciones.count { it.estado == EstadoFaena.AUTORIZADA }
    }

    if (mostrarCalendario) {
        CalendarioHistorial(filtro.fecha, onCerrar = { mostrarCalendario = false }, onAplicar = {
            onFecha(it)
            mostrarCalendario = false
        })
    }
    Scaffold(
        topBar = { BarraFaena(titulo = "Historial de faenas") },
        bottomBar = { MainBottomBar(Tab.HISTORIAL, tabs, onTab) },
        containerColor = HistorialFondo
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 19.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            item { SelectorHistorial(mostrarBuzos, onSeleccionar = { mostrarBuzos = it }) }
            if (mostrarBuzos) {
                item {
                    Text(
                        "ESTADO DIARIO E HISTORIAL POR BUZO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF42658C),
                        fontSize = 12.sp
                    )
                }
                when {
                    state.cargando -> item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Text("Cargando historial de buzos…", Modifier.padding(18.dp), color = HistorialSecundario)
                        }
                    }
                    state.error != null -> item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(state.error, color = MaterialTheme.colorScheme.error)
                                OutlinedButton(onClick = onReintentar) { Text("Reintentar") }
                            }
                        }
                    }
                    else -> items(state.buzos, key = { it.buzo.id }) { buzo ->
                        BuzoEstadoCard(buzo)
                    }
                }
            } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    IndicadorCard("TOTAL FAENAS", "${state.total}", "reg", "faenas registradas", Icons.AutoMirrored.Filled.DirectionsRun, Modifier.weight(1f), AquaAzulAccion)
                    val horas = state.tiempoFondoMinutos / 60
                    val minutos = state.tiempoFondoMinutos % 60
                    IndicadorCard("TIEMPO FONDO", "${horas}h ${minutos}m", "", "acumulado", Icons.Default.Timer, Modifier.weight(1f), Color(0xFF42658C))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    val colorAlertas = if (state.alertasVelocidad > 0) AquaRojoEstado else AquaVerdeEstado
                    IndicadorCard("ALERTAS DE VELOCIDAD", "${state.alertasVelocidad}", "alertas", "ascenso y descenso", Icons.Default.Shield, Modifier.weight(1f), colorAlertas)
                    val pieActivos = when {
                        autorizadasPendientes > 0 -> "$autorizadasPendientes autorizada${if (autorizadasPendientes == 1) "" else "s"} por iniciar"
                        else -> "inmersiones en ejecución"
                    }
                    val colorActivos = if (autorizadasPendientes > 0) AquaVerdeEstado else Color(0xFF42658C)
                    IndicadorCard("BUZOS ACTIVOS", "${state.buzosActivos}", "en turno", pieActivos, Icons.Default.Group, Modifier.weight(1f), colorActivos)
                }
            }

            if (operacionesActivas.isNotEmpty()) {
                item {
                    SeccionOperacionesActivas(
                        operaciones = operacionesActivas,
                        rol = rol,
                        onDetalle = onDetalle
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(
                        value = filtro.texto,
                        onValueChange = onTexto,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Buscar por buzo o jaula…", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF42658C)) },
                        trailingIcon = {
                            IconButton(onClick = { mostrarCalendario = true }) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = "Filtrar por fecha", tint = HistorialAzul)
                            }
                        },
                        shape = RoundedCornerShape(11.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = Color.White,
                            focusedContainerColor = Color.White
                        )
                    )
                    if (filtro.fecha.isNotBlank()) {
                        Surface(color = AquaAzulAccionSuave, shape = RoundedCornerShape(7.dp)) {
                            Row(Modifier.padding(start = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Fecha: ${filtro.fecha}", color = HistorialAzulNoche, style = MaterialTheme.typography.labelSmall)
                                IconButton(onClick = { onFecha("") }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Default.Close, contentDescription = "Quitar filtro de fecha", tint = HistorialAzul, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoriaHistorial.entries.forEach { categoria ->
                        val cantidad = when (categoria) {
                            CategoriaHistorial.TODAS -> state.total
                            CategoriaHistorial.CERRADAS -> state.cerradas
                            CategoriaHistorial.POR_INICIAR -> state.porIniciar
                            CategoriaHistorial.OBSERVADAS -> state.observadas
                            CategoriaHistorial.EN_CURSO -> state.enCurso
                            CategoriaHistorial.RECHAZADAS -> state.rechazadas
                        }
                        FilterChip(
                            selected = filtro.categoria == categoria,
                            onClick = { onCategoria(categoria) },
                            label = { Text("${categoria.etiqueta.uppercase()} ($cantidad)", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HistorialAzulNoche,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = Color(0xFF334155)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = filtro.categoria == categoria,
                                borderColor = Color(0xFFE5EAF0),
                                selectedBorderColor = HistorialAzulNoche
                            )
                        )
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("BITÁCORA OFICIAL DE INMERSIONES", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF42658C), fontSize = 12.sp)
                    if (filtro.texto.isNotBlank() || filtro.fecha.isNotBlank() || filtro.categoria != CategoriaHistorial.TODAS) {
                        TextButton(onClick = onLimpiar, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                            Text("Limpiar", fontSize = 12.sp)
                        }
                    }
                }
            }

            if (onCierresRecibidos != null) item {
                OutlinedButton(onClick = onCierresRecibidos, modifier = Modifier.fillMaxWidth()) {
                    Text("Cierres recibidos y alertas")
                }
            }
            when {
                state.cargando -> item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Text("Cargando historial…", Modifier.padding(18.dp), color = HistorialSecundario)
                    }
                }
                state.error != null -> item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(state.error, color = MaterialTheme.colorScheme.error)
                            OutlinedButton(onClick = onReintentar) { Text("Reintentar") }
                        }
                    }
                }
                state.faenas.isEmpty() -> item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, tint = HistorialAzul, modifier = Modifier.size(28.dp))
                            Text(if (state.total == 0) "Aún no hay faenas" else "Sin resultados", fontWeight = FontWeight.Bold, color = HistorialTexto)
                            Text(if (state.total == 0) "Las faenas registradas aparecerán aquí." else "Prueba con otros filtros.", color = HistorialSecundario, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                else -> items(state.faenas, key = { it.id }) { item ->
                    FaenaHistorialCard(item = item, rol = rol, onDetalle = { onDetalle(item.id) })
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarioHistorial(fecha: String, onCerrar: () -> Unit, onAplicar: (String) -> Unit) {
    val locale = remember { Locale.forLanguageTag("es-CL") }
    val contexto = LocalContext.current
    val configuracion = LocalConfiguration.current
    val configuracionCalendario = remember(configuracion, locale) {
        Configuration(configuracion).apply { setLocale(locale) }
    }
    val contextoCalendario = remember(contexto, configuracionCalendario) {
        contexto.createConfigurationContext(configuracionCalendario)
    }
    val formato = remember(locale) {
        DateFormat.getDateInstance(DateFormat.LONG, locale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    val estado = remember(fecha, locale) {
        DatePickerState(locale = locale, initialSelectedDateMillis = fecha.aMillisUtc())
    }
    val seleccion = estado.selectedDateMillis
    val colores = MaterialTheme.colorScheme
    val coloresCalendario = DatePickerDefaults.colors(containerColor = colores.surface)
    DatePickerDialog(
        onDismissRequest = onCerrar,
        colors = coloresCalendario,
        confirmButton = {
            Button(enabled = seleccion != null, onClick = {
                seleccion?.let { onAplicar(it.aFechaUtc()) }
            }) { Text("Aplicar filtro") }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        }
    ) {
        CompositionLocalProvider(
            LocalContext provides contextoCalendario,
            LocalConfiguration provides configuracionCalendario
        ) {
            DatePicker(
                state = estado,
                colors = coloresCalendario,
                showModeToggle = false,
                title = {
                    Text(
                        "Filtrar por fecha",
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = colores.primary
                    )
                },
                headline = {
                    Text(
                        seleccion?.let { formato.format(Date(it)) } ?: "Selecciona un día",
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colores.onSurface
                    )
                }
            )
        }
    }
}

@Composable
private fun SelectorHistorial(mostrarBuzos: Boolean, onSeleccionar: (Boolean) -> Unit) {
    val colores = MaterialTheme.colorScheme
    val formaOpcion = MaterialTheme.shapes.small
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colores.surface,
        border = BorderStroke(1.dp, colores.outlineVariant)
    ) {
        Row(
            modifier = Modifier.selectableGroup().padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf(
                "Faenas" to Icons.AutoMirrored.Filled.List,
                "Buzos" to Icons.Default.Group
            ).forEachIndexed { indice, (etiqueta, icono) ->
                val esBuzos = indice == 1
                val seleccionado = mostrarBuzos == esBuzos
                val contenido = if (seleccionado) colores.onPrimary else colores.onSurfaceVariant
                Row(
                    modifier = Modifier.weight(1f).clip(formaOpcion)
                        .background(if (seleccionado) colores.primary else colores.secondaryContainer)
                        .selectable(seleccionado, role = Role.Tab, onClick = { onSeleccionar(esBuzos) })
                        .heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        icono,
                        contentDescription = null,
                        tint = contenido,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(etiqueta, style = MaterialTheme.typography.titleSmall, color = contenido)
                }
            }
        }
    }
}

@Composable
private fun BuzoEstadoCard(estado: EstadoDiarioBuzo) {
    var expandido by remember(estado.buzo.id) { mutableStateOf(false) }
    val acento = if (estado.bloqueado) AquaRojoEstado else AquaVerdeEstado
    val fondo = if (estado.bloqueado) Color(0xFFFEF2F2) else Color(0xFFE5F8F1)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, acento.copy(alpha = 0.45f))
    ) {
        Column(
            Modifier.fillMaxWidth().padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Icon(Icons.Default.Group, contentDescription = null, tint = HistorialAzul)
                Column(Modifier.weight(1f)) {
                    Text(estado.buzo.nombre, fontWeight = FontWeight.Bold, color = HistorialTexto)
                    Text("ID: ${estado.buzo.id}", style = MaterialTheme.typography.bodySmall, color = HistorialSecundario)
                }
                Surface(color = AquaAzulAccionSuave, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        estado.buzo.categoria.etiqueta,
                        Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        color = HistorialAzulNoche,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Surface(color = fondo, shape = RoundedCornerShape(8.dp)) {
                Column(Modifier.fillMaxWidth().padding(9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "Hoy (${estado.fecha}): ${estado.inmersionesHoy}/${estado.buzo.categoria.maxInmersionesDiarias} inmersiones · ${estado.minutosHoy}/${estado.buzo.categoria.maxMinutosDiarios} min",
                        color = HistorialTexto,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (estado.bloqueado) "Bloqueado por límite diario: ${estado.motivoBloqueo}" else "Disponible",
                        color = acento,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            OutlinedButton(
                onClick = { expandido = !expandido },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (expandido) "Ocultar historial (${estado.historial.size})" else "Ver historial (${estado.historial.size})")
            }
            if (expandido) {
                if (estado.historial.isEmpty()) {
                    Text("Este buzo aún no tiene inmersiones registradas.", color = HistorialSecundario, style = MaterialTheme.typography.bodySmall)
                } else {
                    estado.historial.forEach { inmersion ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFFF7F9FC),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    "${inmersion.fecha} · ${inmersion.centroCultivo.ifBlank { "Centro sin asignar" }}",
                                    color = HistorialTexto,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val duracion = inmersion.duracionMinutos?.let { "$it min" } ?: "En curso"
                                Text(
                                    "Duración: $duracion · Estado: ${inmersion.estado.name.replace('_', ' ')}",
                                    color = HistorialSecundario,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                inmersion.profundidadMaximaMetros?.let {
                                    Text(
                                        "Profundidad máxima: ${String.format(Locale.ROOT, "%.1f", it)} m",
                                        color = HistorialSecundario,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (inmersion.observaciones.isNotBlank()) {
                                    Text("Observación: ${inmersion.observaciones}", color = HistorialSecundario, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeccionOperacionesActivas(
    operaciones: List<HistorialItem>,
    rol: Rol,
    onDetalle: (String) -> Unit
) {
    val esSupervisor = rol == Rol.SUPERVISOR
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.5.dp, Color(0xFF93C5FD)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = AquaAzulAccionSuave, shape = CircleShape) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = HistorialAzul,
                        modifier = Modifier.padding(5.dp).size(15.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (esSupervisor) "OPERACIONES ACTIVAS / POR INICIAR" else "OPERACIONES EN SEGUIMIENTO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = HistorialAzulNoche,
                        fontSize = 12.sp
                    )
                    Text(
                        if (esSupervisor) "Faenas autorizadas o en curso listas para gestionar"
                        else "Inmersiones autorizadas o actualmente en ejecución",
                        style = MaterialTheme.typography.bodySmall,
                        color = HistorialSecundario,
                        fontSize = 12.sp
                    )
                }
                Surface(color = HistorialAzul, shape = CircleShape) {
                    Text(
                        operaciones.size.toString(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            operaciones.forEach { item ->
                val autorizada = item.estado == EstadoFaena.AUTORIZADA
                val acento = if (autorizada) AquaVerdeEstado else HistorialAzul
                val fondoSuave = if (autorizada) Color(0xFFE5F8F1) else AquaAzulAccionSuave
                val badge = if (autorizada) "AUTORIZADA" else "EN CURSO"
                val aviso = if (autorizada) {
                    "Autorizada por Jefatura · Lista para iniciar inmersión"
                } else {
                    "Inmersión en curso · Pendiente de cierre"
                }
                val textoBoton = when {
                    autorizada && esSupervisor -> "INICIAR INMERSIÓN"
                    !autorizada && esSupervisor -> "FINALIZAR Y CERRAR FAENA"
                    else -> "VER SEGUIMIENTO ACTIVO"
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFAFCFF),
                    border = BorderStroke(1.dp, acento.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.centroCultivo.ifBlank { "Centro sin asignar" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = HistorialTexto,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Buzo: ${item.buzoAsignado.ifBlank { "Por asignar" }} · ${item.fecha.ifBlank { "S/F" }} ${item.hora}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HistorialSecundario,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(color = fondoSuave, shape = CircleShape) {
                                Text(
                                    badge,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = acento,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Surface(color = fondoSuave, shape = RoundedCornerShape(7.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (autorizada) Icons.Default.CheckCircle else Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = acento,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    aviso,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = acento,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Button(
                            onClick = { onDetalle(item.id) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = acento, contentColor = Color.White)
                        ) {
                            Text(textoBoton, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun String.aMillisUtc(): Long? {
    if (isBlank()) return null
    return runCatching {
        SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }.parse(this)?.time
    }.getOrNull()
}

private fun Long.aFechaUtc(): String = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).apply {
    timeZone = TimeZone.getTimeZone("UTC")
}.format(Date(this))

@Composable
private fun IndicadorCard(titulo: String, valor: String, sufijo: String, pie: String, icono: ImageVector, modifier: Modifier = Modifier, color: Color) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
        shape = RoundedCornerShape(11.dp)
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 100.dp).padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(titulo, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = AquaTextoSecundario, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(valor, style = MaterialTheme.typography.headlineSmall, color = Color(0xFF102033), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                if (sufijo.isNotBlank()) Text(sufijo, Modifier.padding(bottom = 3.dp), style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Text(pie, style = MaterialTheme.typography.labelSmall, color = color, fontSize = 12.sp)
        }
    }
}

@Composable
private fun FaenaHistorialCard(item: HistorialItem, rol: Rol, onDetalle: () -> Unit) {
    val estilo = estiloEstado(item, rol)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, estilo.color.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.width(4.dp).heightIn(min = 138.dp).background(estilo.color))
            Column(Modifier.weight(1f).padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Surface(color = AquaAzulAccionSuave, shape = RoundedCornerShape(4.dp)) {
                                Text(item.fecha.ifBlank { "S/F" }, Modifier.padding(horizontal = 5.dp, vertical = 2.dp), color = Color(0xFF334155), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            if (item.hora.isNotBlank()) {
                                Text(item.hora, color = HistorialSecundario, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text("⌖ ${item.centroCultivo.ifBlank { "Centro sin asignar" }}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF334155), fontSize = 12.sp)
                    }
                    Surface(color = estilo.suave, shape = CircleShape) {
                        Text(estilo.etiqueta.uppercase(), Modifier.padding(horizontal = 8.dp, vertical = 4.dp), color = estilo.color, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                if (estilo.mensajeOperativo != null) {
                    Surface(color = estilo.suave, shape = RoundedCornerShape(7.dp)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (item.estado == EstadoFaena.PRECHEQUEO && (item.resultado == ResultadoFaena.OBSERVADO || item.resultado == ResultadoFaena.REQUIERE_REVISION)) Icons.Default.WarningAmber else estilo.iconoBoton,
                                contentDescription = null,
                                tint = estilo.color,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                estilo.mensajeOperativo,
                                color = HistorialTexto,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(1.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DatoFaena("BUZO", item.buzoAsignado.ifBlank { "Por asignar" }, Modifier.weight(1f))
                    DatoFaena("SUPERVISOR", item.supervisorACargo.ifBlank { "Por asignar" }, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    MetricaFaena("TIEMPO FONDO", item.tiempoFondoMinutos?.let { "${it} min" } ?: "—", Modifier.weight(1f))
                    MetricaFaena("PRESIÓN", item.encuesta?.let { "${it.sistolica}/${it.diastolica}" } ?: "—", Modifier.weight(1f))
                    MetricaFaena("SPO₂", item.encuesta?.let { "${it.saturacion}%" } ?: "—", Modifier.weight(1f))
                }
                item.alertasVelocidad.forEach { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }

                if (estilo.botonPrimario) {
                    Button(
                        onClick = onDetalle,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        contentPadding = PaddingValues(6.dp),
                        shape = RoundedCornerShape(7.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = estilo.color, contentColor = Color.White)
                    ) {
                        Icon(estilo.iconoBoton, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(estilo.textoBoton.uppercase(), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                } else {
                    OutlinedButton(
                        onClick = onDetalle,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        contentPadding = PaddingValues(4.dp),
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(0.dp, Color.Transparent),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = estilo.suave, contentColor = if (item.estado == EstadoFaena.CERRADA) HistorialAzulNoche else estilo.color)
                    ) {
                        Icon(estilo.iconoBoton, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(5.dp))
                        Text(estilo.textoBoton.uppercase(), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DatoFaena(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 7.dp, vertical = 5.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF42658C), fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Text(value, style = MaterialTheme.typography.labelMedium, color = HistorialTexto, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}

@Composable
private fun MetricaFaena(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = Color(0xFFEAF1FF), shape = RoundedCornerShape(5.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF42658C), fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleSmall, color = HistorialTexto, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
        }
    }
}

private fun estiloEstado(item: HistorialItem, rol: Rol): EstiloTarjetaFaena {
    val esSupervisor = rol == Rol.SUPERVISOR
    return when {
        item.estado == EstadoFaena.RECHAZADA -> EstiloTarjetaFaena(
            etiqueta = "Rechazada",
            color = AquaRojoEstado,
            suave = Color(0xFFFEF2F2),
            mensajeOperativo = "Operación rechazada por Jefatura.",
            textoBoton = "Revisar rechazo",
            iconoBoton = Icons.Default.Cancel,
            botonPrimario = false
        )
        item.estado == EstadoFaena.AUTORIZADA -> EstiloTarjetaFaena(
            etiqueta = "Autorizada",
            color = AquaVerdeEstado,
            suave = Color(0xFFE5F8F1),
            mensajeOperativo = "Aprobada por Jefatura · Lista para iniciar inmersión.",
            textoBoton = if (esSupervisor) "Iniciar inmersión" else "Ver detalle",
            iconoBoton = Icons.Default.PlayArrow,
            botonPrimario = esSupervisor
        )
        item.estado == EstadoFaena.EN_EJECUCION -> EstiloTarjetaFaena(
            etiqueta = "En curso",
            color = AquaAzulAccion,
            suave = AquaAzulAccionSuave,
            mensajeOperativo = "Inmersión en ejecución · Pendiente de cierre.",
            textoBoton = if (esSupervisor) "Finalizar y cerrar faena" else "Ver seguimiento",
            iconoBoton = Icons.Default.CheckCircle,
            botonPrimario = esSupervisor
        )
        item.estado == EstadoFaena.CERRADA -> EstiloTarjetaFaena(
            etiqueta = "Finalizada",
            color = Color(0xFF0F766E),
            suave = Color(0xFFE5EEFF),
            mensajeOperativo = null,
            textoBoton = "Ver bitácora",
            iconoBoton = Icons.Default.Visibility,
            botonPrimario = false
        )
        item.resultado == ResultadoFaena.REQUIERE_REVISION -> EstiloTarjetaFaena(
            etiqueta = "Requiere revisión",
            color = AquaRojoEstado,
            suave = Color(0xFFFEF2F2),
            mensajeOperativo = "Requiere revisión antes de autorizar.",
            textoBoton = "Revisar solicitud",
            iconoBoton = Icons.Default.Schedule,
            botonPrimario = false
        )
        item.resultado == ResultadoFaena.OBSERVADO -> EstiloTarjetaFaena(
            etiqueta = "Observada",
            color = AquaAmbarEstado,
            suave = Color(0xFFFFF7E6),
            mensajeOperativo = "Faena con observaciones para revisión.",
            textoBoton = "Revisar observaciones",
            iconoBoton = Icons.Default.Schedule,
            botonPrimario = false
        )
        else -> EstiloTarjetaFaena(
            etiqueta = "En revisión",
            color = Color(0xFF42658C),
            suave = Color(0xFFEAF1FF),
            mensajeOperativo = "Pendiente de autorización de Jefatura.",
            textoBoton = "Ver solicitud",
            iconoBoton = Icons.Default.Schedule,
            botonPrimario = false
        )
    }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 850)
@Composable
fun HistorialScreenPreview() {
    AquaFlowTheme {
        HistorialScreen(
            state = HistorialUiState(cargando = false, filtro = HistorialFiltro()),
            tabs = listOf(Tab.INICIO, Tab.HISTORIAL),
            rol = Rol.JEFE,
            onTexto = {}, onCategoria = {}, onLimpiar = {}, onReintentar = {}, onDetalle = {}, onTab = {}
        )
    }
}
