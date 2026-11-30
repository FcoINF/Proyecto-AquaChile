package com.duoc.aquaflow.ui.components

import androidx.compose.ui.platform.testTag

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.aquaflow.domain.ReferenciaDescompresion
import com.duoc.aquaflow.domain.Reglas
import com.duoc.aquaflow.domain.ReglasCierre
import com.duoc.aquaflow.model.FamiliaTablas
import com.duoc.aquaflow.model.MedicionesInmersion
import com.duoc.aquaflow.model.RegistroCierre
import com.duoc.aquaflow.model.OrigenMedicion
import com.duoc.aquaflow.ui.theme.SemaforoAmarillo
import com.duoc.aquaflow.viewmodel.CierreFaenaViewModel
import kotlinx.coroutines.delay

@Composable
fun CierreFaenaFormulario(
    id: String,
    ocupado: Boolean = false,
    bloqueo: String? = null,
    familiaTablas: FamiliaTablas? = null,
    iniciadoEn: Long? = null,
    onCerrar: (RegistroCierre) -> Unit
) {
    val vm: CierreFaenaViewModel = viewModel(key = "cierre-$id")
    val ui by vm.ui.collectAsState()
    var confirmar by remember { mutableStateOf<RegistroCierre?>(null) }
    var mostrarPendientes by rememberSaveable(id) { mutableStateOf(false) }
    val maximoMinutos by produceState(
        initialValue = iniciadoEn?.let { ReglasCierre.maximoDuracion(it, System.currentTimeMillis()) },
        key1 = iniciadoEn
    ) {
        if (iniciadoEn != null) {
            while (true) {
                value = ReglasCierre.maximoDuracion(iniciadoEn, System.currentTimeMillis())
                delay(1_000)
            }
        } else {
            value = null
        }
    }
    val duracionValida = ui.duracionIngresada?.takeIf { it > 0 }
    val fondoValido = ui.fondoIngresado?.takeIf { it > 0 }
    val profundidadValida = ui.profundidadIngresada?.takeIf(ReglasCierre::medicionPositiva)
    val filaTabla = if (familiaTablas != null && profundidadValida != null) {
        ReferenciaDescompresion.fila(familiaTablas, profundidadValida)
    } else null
    val limiteTabla = filaTabla?.limiteMinutos
    val referenciaFondo = when {
        familiaTablas == null -> "Tabla de descompresión: familia sin configurar."
        profundidadValida == null -> "Ingresa la profundidad para consultar el límite de fondo sin paradas."
        filaTabla == null -> "La profundidad está fuera de las filas disponibles para esta consulta."
        else -> {
            val profundidadTabulada = java.text.NumberFormat.getNumberInstance().format(filaTabla.profundidadMetros)
            val fuente = "Familia ${familiaTablas.titulo} · ${familiaTablas.tablaSinParadas} · fila $profundidadTabulada m"
            val limite = limiteTabla?.let { "Límite sin paradas para inmersión simple con aire: $it min." }
                ?: "La fila carece de un límite numérico en minutos."
            "$fuente\n$limite"
        }
    }
    val maximoFondo = listOfNotNull(duracionValida, maximoMinutos).minOrNull()
    val errorTiempoFondo = ReglasCierre.errorTiempoFondo(ui.fondoIngresado, duracionValida)
        ?: maximoMinutos?.takeIf { fondoValido != null && fondoValido > it }?.let {
            "El tiempo de fondo no puede superar los $it min disponibles desde el inicio registrado."
        }
    val guiaDuracion = when (val maximo = maximoMinutos) {
        null -> "Desde que el buzo deja la superficie hasta que vuelve a ella. Incluye el ascenso y las paradas realizadas."
        0 -> "La fecha y hora actuales deben ser posteriores al inicio registrado."
        else -> "Hasta $maximo min desde el inicio registrado. Incluye el ascenso y las paradas realizadas."
    }

    MedicionDecimal(
        "Profundidad máxima (m)", ui.profundidad, ui.profundidadIngresada, vm::profundidad,
        mostrarPendientes, ocupado,
        referencia = "Tope general con aire: ${ReferenciaDescompresion.PROFUNDIDAD_MAXIMA_CON_AIRE_METROS} m. " +
            "El límite aplicable depende del equipo y la autorización."
    )
    CampoNumericoCierre(
        "Tiempo de fondo (minutos)", ui.fondo, vm::fondo,
        guia = maximoFondo?.let { "Incluye el descenso. Máximo para este registro: $it min." }
            ?: "Desde que el buzo deja la superficie hasta que abandona el fondo. Incluye el descenso.",
        error = errorTiempoFondo,
        mostrarPendientes = mostrarPendientes, ocupado = ocupado, referencia = referenciaFondo
    )
    if (familiaTablas != null && limiteTabla != null) {
        ComparacionTiempoFondo(id, familiaTablas, limiteTabla, fondoValido.takeIf { errorTiempoFondo == null })
    }
    CampoNumericoCierre(
        "Tiempo de inmersión (minutos)", ui.minutos, vm::minutos,
        guia = guiaDuracion,
        error = ReglasCierre.errorDuracion(ui.duracionIngresada, maximoMinutos),
        mostrarPendientes = mostrarPendientes, ocupado = ocupado,
        referencia = "La tabla no fija un máximo único. El tiempo total depende del perfil de ascenso y las paradas."
    )
    MedicionDecimal(
        "Velocidad máxima de descenso (m/min)", ui.descenso, ui.descensoIngresado, vm::descenso,
        mostrarPendientes, ocupado,
        referencia = "Límite de referencia con aire: ${MedicionesInmersion.LIMITE_DESCENSO} m/min.",
        limiteRevision = MedicionesInmersion.LIMITE_DESCENSO
    )
    MedicionDecimal(
        "Velocidad máxima de ascenso (m/min)", ui.ascenso, ui.ascensoIngresado, vm::ascenso,
        mostrarPendientes, ocupado,
        referencia = if (familiaTablas == FamiliaTablas.AMERICANA) {
            "Tabla Americana: ${MedicionesInmersion.LIMITE_ASCENSO} m/min nominales. " +
                "Admite de 6 a 12 m/min en los tramos indicados."
        } else {
            "Referencia de ascenso con aire: ${MedicionesInmersion.LIMITE_ASCENSO} m/min."
        },
        limiteRevision = MedicionesInmersion.LIMITE_ASCENSO
    )
    Text("Origen de las mediciones", style = MaterialTheme.typography.titleSmall)
    if (mostrarPendientes && ui.origen == null) {
        Text("Selecciona el origen de las mediciones.", color = MaterialTheme.colorScheme.error)
    }
    OrigenMedicion.entries.forEach { origen ->
        FilterChip(
            selected = ui.origen == origen,
            onClick = { vm.origen(origen) },
            label = { Text(origen.texto) },
            enabled = !ocupado
        )
    }
    val faltanObservaciones = mostrarPendientes && ui.observaciones.isBlank()
    OutlinedTextField(
        ui.observaciones, vm::observaciones, label = { Text("Observaciones de salida") },
        supportingText = { Text(if (faltanObservaciones) "Registra las observaciones de salida." else "Si no hubo novedades, indícalo aquí.") },
        isError = faltanObservaciones, enabled = !ocupado, modifier = Modifier.fillMaxWidth()
    )
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        CircularCheckbox(
            checked = ui.revisionSalida,
            onCheckedChange = vm::revision,
            contentDescription = "Revisión de salida realizada",
            enabled = !ocupado
        )
        Text("Revisión de salida realizada")
    }
    if (mostrarPendientes && !ui.revisionSalida) {
        Text("Confirma que se realizó la revisión de salida.", color = MaterialTheme.colorScheme.error)
    }
    Text("Salud posterior a la inmersión", style = MaterialTheme.typography.titleMedium)
    CampoSaludCierre("Presión sistólica de salida", ui.sistolica, vm::sistolica,
        Reglas.RANGO_SISTOLICA, "mmHg", mostrarPendientes, ocupado)
    CampoSaludCierre("Presión diastólica de salida", ui.diastolica, vm::diastolica,
        Reglas.RANGO_DIASTOLICA, "mmHg", mostrarPendientes, ocupado)
    CampoSaludCierre("Saturación de salida (%)", ui.saturacion, vm::saturacion,
        Reglas.RANGO_SATURACION, "%", mostrarPendientes, ocupado)

    if (ui.error != null) Text("Revisa los campos indicados para cerrar la faena.", color = MaterialTheme.colorScheme.error)
    bloqueo?.let { Text(it, modifier = Modifier.testTag("alerta-bloqueo-cierre"), color = MaterialTheme.colorScheme.error) }
    Button(enabled = !ocupado && bloqueo == null, onClick = {
        val maximo = iniciadoEn?.let { ReglasCierre.maximoDuracion(it, System.currentTimeMillis()) }
        val cierre = vm.validar(maximo)
        if (cierre == null) mostrarPendientes = true
        confirmar = cierre
    }, modifier = Modifier.fillMaxWidth()) {
        Text("Cerrar faena")
    }
    confirmar?.let { cierre ->
        AlertDialog(
            onDismissRequest = { confirmar = null }, title = { Text("¿Confirmar cierre?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("El cierre quedará registrado con tu usuario y la fecha y hora del dispositivo. No se podrá sobrescribir.")
                    cierre.mediciones?.alertas.orEmpty().forEach { AvisoMedicion(it) }
                }
            },
            confirmButton = { TextButton(enabled = !ocupado && bloqueo == null, onClick = { confirmar = null; onCerrar(cierre) }) { Text("Confirmar cierre") } },
            dismissButton = { TextButton(onClick = { confirmar = null }) { Text("Volver") } }
        )
    }
}

@Composable
private fun ComparacionTiempoFondo(
    id: String,
    familia: FamiliaTablas,
    limite: Int,
    tiempoFondo: Int?
) {
    var mostrar by rememberSaveable(id, familia) { mutableStateOf(false) }
    TextButton(onClick = { mostrar = !mostrar }) {
        Text(if (mostrar) "Ocultar comparación" else "Comparar como inmersión simple con aire")
    }
    if (mostrar) {
        Text(
            "Para una inmersión sucesiva, usa el antecedente de nitrógeno residual correspondiente.",
            style = MaterialTheme.typography.bodySmall
        )
        if (tiempoFondo != null) {
            when {
                tiempoFondo > limite -> AvisoMedicion(
                    "El tiempo de fondo ingresado supera en ${tiempoFondo - limite} min el límite de referencia. Revisa la bitácora."
                )
                tiempoFondo == limite -> Text(
                    "El tiempo de fondo ingresado coincide con el límite de referencia.",
                    style = MaterialTheme.typography.bodySmall
                )
                else -> Text(
                    "El tiempo de fondo ingresado está por debajo del límite de referencia.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun CampoNumericoCierre(
    etiqueta: String,
    valor: String,
    actualizar: (String) -> Unit,
    guia: String?,
    error: String?,
    mostrarPendientes: Boolean,
    ocupado: Boolean,
    teclado: KeyboardType = KeyboardType.Number,
    referencia: String? = null
) {
    val errorVisible = error?.takeIf { valor.isNotBlank() || mostrarPendientes }
    OutlinedTextField(
        value = valor,
        onValueChange = actualizar,
        label = { Text(etiqueta) },
        supportingText = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                (errorVisible ?: guia)?.let { Text(it) }
                referencia?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        },
        enabled = !ocupado,
        isError = errorVisible != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun MedicionDecimal(
    etiqueta: String,
    valor: String,
    numero: Double?,
    actualizar: (String) -> Unit,
    mostrarPendientes: Boolean,
    ocupado: Boolean,
    limiteRevision: Int? = null,
    referencia: String? = null
) {
    val valido = ReglasCierre.medicionPositiva(numero)
    CampoNumericoCierre(
        etiqueta, valor, actualizar, guia = null,
        error = "Ingresa un número mayor que cero.".takeUnless { valido },
        mostrarPendientes = mostrarPendientes, ocupado = ocupado, teclado = KeyboardType.Decimal,
        referencia = referencia
    )
    if (numero != null && valido && limiteRevision != null && numero > limiteRevision) {
        AvisoMedicion("AquaFlow registrará para revisión la velocidad ingresada por superar $limiteRevision m/min.")
    }
}

@Composable
private fun CampoSaludCierre(
    etiqueta: String,
    valor: String,
    actualizar: (String) -> Unit,
    rango: IntRange,
    unidad: String,
    mostrarPendientes: Boolean,
    ocupado: Boolean
) {
    val rangoAdmitido = "${rango.first} a ${rango.last} $unidad"
    CampoNumericoCierre(
        etiqueta, valor, actualizar, guia = "Rango de registro: $rangoAdmitido.",
        error = "Ingresa un valor entre $rangoAdmitido.".takeIf { valor.toIntOrNull()?.let { it in rango } != true },
        mostrarPendientes = mostrarPendientes, ocupado = ocupado
    )
}

@Composable
private fun AvisoMedicion(mensaje: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = SemaforoAmarillo.copy(alpha = 0.2f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Text(mensaje, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
    }
}
