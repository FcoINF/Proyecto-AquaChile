package com.duoc.aquaflow.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.res.painterResource
import com.duoc.aquaflow.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.duoc.aquaflow.model.EstadoFaena
import com.duoc.aquaflow.model.FaenaGuardada
import com.duoc.aquaflow.model.Rol
import com.duoc.aquaflow.model.Usuario
import com.duoc.aquaflow.ui.components.AquaSectionCard
import com.duoc.aquaflow.ui.components.BarraPronosticoUbicacion
import com.duoc.aquaflow.ui.components.DatosMediciones
import com.duoc.aquaflow.ui.navigation.MainBottomBar
import com.duoc.aquaflow.ui.navigation.Tab
import com.duoc.aquaflow.ui.theme.AquaAmbarEstado
import com.duoc.aquaflow.ui.theme.AquaAzul
import com.duoc.aquaflow.ui.theme.AquaAzulAccion
import com.duoc.aquaflow.ui.theme.AquaFlowTheme
import com.duoc.aquaflow.ui.theme.AquaVerdeEstado
import com.duoc.aquaflow.ui.theme.colorTema
import com.duoc.aquaflow.ui.theme.AzulAccionOscura
import com.duoc.aquaflow.ui.theme.coloresBotonPrincipal
import com.duoc.aquaflow.ui.theme.AquaAzulSeparador
import com.duoc.aquaflow.ui.theme.AquaAzulAccionSuave

private val AzulAccion: Color
    @Composable get() = colorTema(AquaAzulAccion, AzulAccionOscura)
private val TextoSecundario: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val VerdeEstado: Color
    @Composable get() = colorTema(AquaVerdeEstado, MaterialTheme.colorScheme.onTertiaryContainer)

@Composable
fun DashboardScreen(
    usuario: Usuario,
    modoOscuro: Boolean = false,
    onModoOscuro: ((Boolean) -> Unit)? = null,
    tabs: List<Tab>,
    faenas: List<FaenaGuardada> = emptyList(),
    onNuevaFaena: () -> Unit,
    onTab: (Tab) -> Unit,
    onSalir: () -> Unit,
    cargando: Boolean = false,
    error: String? = null,
    onReintentar: () -> Unit = {},
    onVerFaena: (String) -> Unit = {},
    onAbrirBorradores: () -> Unit = {},
    onVerHistorial: () -> Unit = { onTab(Tab.HISTORIAL) },
    onAperturasRecibidas: (() -> Unit)? = null,
    envios: List<com.duoc.aquaflow.data.local.EnvioFaena> = emptyList(),
    onReintentarEnvio: (String) -> Unit = {},
    pronostico: com.duoc.aquaflow.viewmodel.PronosticoUbicacionViewModel? = null,
    faenaDemostracion: FaenaGuardada? = null
) {
    val puedeCrear = usuario.rol == Rol.SUPERVISOR
    val borradores = faenas.filter { it.decision == null }
    val nombre = usuario.nombre.substringBefore(" ")
    val tabsDashboard = tabs.filter { it != Tab.ENCUESTA }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).statusBarsPadding()) {
                CabeceraDashboard(usuario = usuario, modoOscuro = modoOscuro, onModoOscuro = onModoOscuro, onSalir = onSalir)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = { MainBottomBar(Tab.INICIO, tabsDashboard, onTab) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            pronostico?.let { BarraPronosticoUbicacion(it) }

            Card(
                modifier = Modifier.fillMaxWidth().then(if (!puedeCrear) Modifier.heightIn(min = 198.dp) else Modifier),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = colorTema(AquaAzul, MaterialTheme.colorScheme.surfaceContainerHigh))
            ) {
                Box {
                    if (puedeCrear) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(112.dp)) {
                            val centerX = size.width * 0.86f
                            val centerY = size.height * 0.5f
                            val baseRadius = size.height * 0.44f
                            listOf(0.75f, 1.12f, 1.5f).forEachIndexed { index, factor ->
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.08f - index * 0.015f),
                                    radius = baseRadius * factor,
                                    center = androidx.compose.ui.geometry.Offset(centerX, centerY),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("PANEL OPERATIVO", style = MaterialTheme.typography.labelMedium, color = AquaAzulSeparador)
                            Text("Hola, $nombre", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            Text("Gestiona la preparación y seguridad de cada faena.", style = MaterialTheme.typography.bodyMedium, color = colorTema(AquaAzulAccionSuave, Color(0xFFE0E7EF)))
                        }
                    } else {
                        Box(Modifier.fillMaxWidth()) {
                            Surface(
                                modifier = Modifier.align(Alignment.BottomEnd).size(width = 150.dp, height = 150.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(topStart = 24.dp)
                            ) {}
                            Column(Modifier.padding(horizontal = 20.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(color = AzulAccion, shape = RoundedCornerShape(5.dp)) {
                                    Text("♙ PANEL OPERATIVO • CONTROL DE GESTIÓN", Modifier.padding(horizontal = 8.dp, vertical = 5.dp), color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                                Text("Hola, Jefe!", style = MaterialTheme.typography.headlineLarge, color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                Text(
                                    "Supervisa faenas en tiempo real, audita pre-chequeos normativos DPR-24 / DS 752 y valida las operaciones pendientes de tu autorización formal.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colorTema(AquaAzulAccionSuave, Color(0xFF9AA8B7))
                                )
                            }
                        }
                    }
                }
            }

            if (puedeCrear) {
                AquaSectionCard(
                    title = "Comenzar una faena",
                    subtitle = "Registra al equipo, las condiciones y los controles previos."
                ) {
                    Button(
                        onClick = onNuevaFaena,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = coloresBotonPrincipal()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Text("Nueva faena y checklist AST", modifier = Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }

            if (onAperturasRecibidas != null) {
                OutlinedButton(onClick = onAperturasRecibidas, modifier = Modifier.fillMaxWidth()) {
                    Text(if (puedeCrear) "Mis expedientes en el servidor" else "Aperturas recibidas")
                }
            }
            if (envios.isNotEmpty()) {
                Text("Sincronización de expedientes", style = MaterialTheme.typography.titleMedium)
                envios.sortedBy { it.estado == "SINCRONIZADO" }.forEach { envio ->
                    val nombreFaena = faenas.firstOrNull { it.resumen.apertura.id == envio.faena }
                        ?.resumen?.apertura?.centroCultivo ?: envio.faena
                    AquaSectionCard(title = nombreFaena) {
                        com.duoc.aquaflow.ui.components.EstadoSincronizacion(envio)
                        if (envio.estado == "ERROR") {
                            OutlinedButton(onClick = { onReintentarEnvio(envio.faena) }) { Text("Reintentar envío") }
                        }
                    }
                }
            }

            when {
                cargando -> Text("Cargando faenas…")
                error != null -> AquaSectionCard(title = "No se pudo actualizar el inicio") {
                    Text(error)
                    OutlinedButton(onClick = onReintentar) { Text("Reintentar") }
                }
                !puedeCrear -> com.duoc.aquaflow.ui.components.PanelAdministrador(faenas, onVerFaena)
            }

            if (puedeCrear) {
                val ejemplo = faenaDemostracion.takeIf {
                    !cargando && error == null && faenas.none { faena -> faena.cierre?.mediciones != null }
                }
                val registrada = if (faenaDemostracion == null) faenas.firstOrNull()
                else faenas.firstOrNull { it.cierre?.mediciones != null } ?: faenas.firstOrNull()
                UltimaFaenaCard(ejemplo ?: registrada, onVerHistorial, demostracion = ejemplo != null)
            }

            if (puedeCrear) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("MÓDULOS DE TERRENO", style = MaterialTheme.typography.labelLarge, color = colorTema(AquaAzul, MaterialTheme.colorScheme.onSurface))
                    ModuloTerreno(
                        titulo = "Borradores por completar",
                        descripcion = "Continúa con las faenas que guardaste.",
                        detalle = if (cargando || error != null) null else "${borradores.size} pendiente${if (borradores.size == 1) "" else "s"}",
                        onClick = onAbrirBorradores
                    )
                }
            }
        }
    }
}

@Composable
private fun CabeceraDashboard(
    usuario: Usuario,
    modoOscuro: Boolean,
    onModoOscuro: ((Boolean) -> Unit)?,
    onSalir: () -> Unit
) {
    var mostrarMenuPerfil by remember { mutableStateOf(false) }
    val rol = if (usuario.rol == Rol.JEFE) "Jefe" else usuario.rol.texto

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                colorFilter = colorTema(Color.Unspecified, MaterialTheme.colorScheme.onPrimaryContainer)
                    .takeIf { it != Color.Unspecified }?.let { androidx.compose.ui.graphics.ColorFilter.tint(it) },
                contentDescription = null,
                modifier = Modifier.size(44.dp)
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("AquaChile", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "Puerto Montt · Operaciones",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box {
            Surface(
                onClick = { mostrarMenuPerfil = true },
                modifier = Modifier.semantics {
                    contentDescription = "Perfil de ${usuario.nombre}, $rol"
                    role = SemanticsRole.Button
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(rol, style = MaterialTheme.typography.labelMedium)
                    Icon(
                        Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp).rotate(if (mostrarMenuPerfil) 180f else 0f)
                    )
                }
            }
            val colores = MaterialTheme.colorScheme
            MaterialTheme(
                colorScheme = colores.copy(surfaceContainer = colores.surface),
                shapes = MaterialTheme.shapes.copy(extraSmall = MaterialTheme.shapes.medium)
            ) {
                DropdownMenu(
                    expanded = mostrarMenuPerfil,
                    onDismissRequest = { mostrarMenuPerfil = false },
                    modifier = Modifier.width(252.dp),
                    offset = DpOffset(0.dp, 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = colores.primaryContainer, contentColor = colores.onPrimaryContainer, shape = CircleShape) {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.padding(9.dp).size(18.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(usuario.nombre.ifBlank { rol }, style = MaterialTheme.typography.titleSmall)
                            if (usuario.nombre.isNotBlank()) {
                                Text(rol, style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), color = colores.outlineVariant)
                    if (onModoOscuro != null) {
                        DropdownMenuItem(
                            text = { Text("Modo oscuro", style = MaterialTheme.typography.labelLarge) },
                            leadingIcon = { Icon(Icons.Default.DarkMode, contentDescription = null, tint = colores.primary) },
                            trailingIcon = {
                                Switch(
                                    checked = modoOscuro,
                                    onCheckedChange = null,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = AzulAccionOscura
                                    )
                                )
                            },
                            modifier = Modifier.semantics {
                                role = SemanticsRole.Switch
                                stateDescription = if (modoOscuro) "Activado" else "Desactivado"
                            },
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            onClick = { onModoOscuro(!modoOscuro) }
                        )
                        HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), color = colores.outlineVariant)
                    }
                    DropdownMenuItem(
                        text = { Text("Cerrar sesión", style = MaterialTheme.typography.labelLarge) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                        colors = MenuDefaults.itemColors(textColor = colores.error, leadingIconColor = colores.error),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        onClick = {
                            mostrarMenuPerfil = false
                            onSalir()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun UltimaFaenaCard(faena: FaenaGuardada?, onVerHistorial: () -> Unit, demostracion: Boolean) {
    if (faena == null) {
        AquaSectionCard(title = "Última faena registrada") {
            Text("Aún no hay faenas registradas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val apertura = faena.resumen.apertura
    val buzo = apertura.buzoAsignado.ifBlank { "Buzo por asignar" }
    val codigo = "ID: F-${apertura.id.take(8).uppercase()}"
    val (estado, estadoColor, estadoFondo) = when (faena.estado) {
        EstadoFaena.AUTORIZADA -> Triple("Por iniciar", VerdeEstado, MaterialTheme.colorScheme.tertiaryContainer)
        EstadoFaena.CERRADA -> Triple("Finalizada", TextoSecundario, MaterialTheme.colorScheme.secondaryContainer)
        EstadoFaena.EN_EJECUCION -> Triple("En ejecución", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
        EstadoFaena.RECHAZADA -> Triple("Rechazada", MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer)
        EstadoFaena.PRECHEQUEO -> Triple("Prechequeo", colorTema(AquaAmbarEstado, Color(0xFFFFD49B)), colorTema(Color(0xFFFFF1D6), Color(0xFF41331E)))
    }
    val detalle = "${apertura.fecha} · ${apertura.hora} - ${apertura.centroCultivo.ifBlank { "Centro sin asignar" }}"
    val cierre = faena.cierre
    val mediciones = cierre?.mediciones
    var mostrarDetalleDemo by rememberSaveable(faena.resumen.apertura.id) { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("●", color = VerdeEstado, style = MaterialTheme.typography.labelMedium)
                Text(if (demostracion) "FAENA DE DEMOSTRACIÓN" else "ÚLTIMA FAENA REGISTRADA", style = MaterialTheme.typography.labelMedium, color = colorTema(Color(0xFF667A97), MaterialTheme.colorScheme.onSurfaceVariant), modifier = Modifier.weight(1f))
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(5.dp)) {
                    Text(codigo, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = colorTema(AquaAzul, MaterialTheme.colorScheme.onSurface))
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colorTema(Color(0xFFE1E5E9), MaterialTheme.colorScheme.outlineVariant)))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp)) {
                    Text("〰", modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(buzo, style = MaterialTheme.typography.titleSmall, color = colorTema(AquaAzul, MaterialTheme.colorScheme.onSurface))

                    Text("◷ $detalle", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    color = estadoFondo,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, estadoColor.copy(alpha = 0.35f))
                ) {
                    Text("✿ $estado", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = estadoColor)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colorTema(Color(0xFFE1E5E9), MaterialTheme.colorScheme.outlineVariant)))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricaFaena("TIEMPO FONDO", mediciones?.tiempoFondoMinutos?.toString() ?: "—", "MIN", Modifier.weight(1f))
                MetricaFaena("PROF. MÁX", mediciones?.profundidadMaximaMetros?.toString() ?: "—", "M", Modifier.weight(1f))
            }
            if (demostracion && mostrarDetalleDemo && cierre != null) {
                HorizontalDivider()
                Text("Supervisor · ${apertura.supervisorACargo}")
                Text("Duración total · ${cierre.duracionMinutos} min")
                mediciones?.let { DatosMediciones(it) }
                Text(cierre.observaciones)
            }
            val textoAccion = when {
                !demostracion -> "Ver Bitácora de Inmersión Completa →"
                mostrarDetalleDemo -> "Ocultar detalle"
                else -> "Ver detalle de la faena"
            }
            TextButton(
                onClick = { if (demostracion) mostrarDetalleDemo = !mostrarDetalleDemo else onVerHistorial() },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(textoAccion, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun MetricaFaena(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp)) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(value, style = MaterialTheme.typography.titleLarge, color = colorTema(AquaAzul, MaterialTheme.colorScheme.onSurface))
                Text(unit, style = MaterialTheme.typography.labelSmall, color = colorTema(Color(0xFF6F7D90), MaterialTheme.colorScheme.onSurfaceVariant), modifier = Modifier.padding(bottom = 3.dp))
            }
        }
    }
}

@Composable
private fun ModuloTerreno(
    titulo: String,
    descripcion: String,
    detalle: String? = null,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = SemanticsRole.Button, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("✓", modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), color = colorTema(AquaAzul, MaterialTheme.colorScheme.onSurface))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleSmall)
                Text(descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (detalle != null) {
                Surface(color = AzulAccion, shape = RoundedCornerShape(50)) {
                    Text(
                        detalle,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            } else {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DashboardScreenPreview() {
    AquaFlowTheme {
        DashboardScreen(
            usuario = Usuario("Carlos Supervisor", "1234", Rol.SUPERVISOR),
            tabs = listOf(Tab.INICIO, Tab.HISTORIAL),
            faenas = emptyList(),
            onNuevaFaena = {},
            onTab = {},
            onSalir = {}
        )
    }
}
