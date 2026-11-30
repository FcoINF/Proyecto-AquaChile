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
import kotlin.math.ceil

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
    val minutosTranscurridos by produceState(
        initialValue = iniciadoEn?.let { ReglasCierre.minutosTranscurridos(it, System.currentTimeMillis()) },
        key1 = iniciadoEn
    ) {
        if (iniciadoEn != null) {
            while (true) {
                value = ReglasCierre.minutosTranscurridos(iniciadoEn, System.currentTimeMillis())
                delay(1_000)
            }
        } else {
            value = null
        }
    }
    val duracionValida = ui.duracionIngresada?.takeIf { it > 0 }
    val fondoValido = ui.fondoIngresado?.takeIf { it > 0 }
    val maximoProfundidad = ReferenciaDescompresion.PROFUNDIDAD_MAXIMA_CON_AIRE_METROS
    val ascensoNominal = MedicionesInmersion.LIMITE_ASCENSO
    val maximoAscensoAmericana = 12
    val profundidadValida = ui.profundidadIngresada?.takeIf(ReglasCierre::medicionPositiva)
    val filaTabla = if (familiaTablas != null && profundidadValida != null) {
        ReferenciaDescompresion.fila(familiaTablas, profundidadValida)
    } else null
    val limiteTabla = filaTabla?.limiteMinutos
    val transcurridos = minutosTranscurridos
    val fondoSuperaTti = fondoValido != null && duracionValida != null && fondoValido > duracionValida
    val excedeLimiteFondo = limiteTabla != null && fondoValido != null && fondoValido > limiteTabla
    val ttiEstimadoSegundos = if (filaTabla != null && profundidadValida != null && fondoValido != null && !excedeLimiteFondo) {
        val segundosAscenso = ceil(profundidadValida * 60 / ascensoNominal).toInt()
        fondoValido * 60L + segundosAscenso
    } else null

    MedicionDecimal(
        "Profundidad máxima (m)", ui.profundidad, ui.profundidadIngresada, vm::profundidad,
        mostrarPendientes, ocupado,
        aviso = "La profundidad supera el tope de $maximoProfundidad m para buceo con aire."
            .takeIf { profundidadValida != null && profundidadValida > maximoProfundidad }
    )
    CampoNumericoCierre(
        "Tiempo de fondo (minutos)", ui.fondo, vm::fondo,
        error = ReglasCierre.errorTiempoFondo(ui.fondoIngresado),
        mostrarPendientes = mostrarPendientes, ocupado = ocupado
    )
    if (fondoSuperaTti) {
        AvisoMedicion("El tiempo de fondo supera el TTI ingresado.")
    } else if (fondoValido != null && transcurridos != null && fondoValido > transcurridos) {
        AvisoMedicion("El tiempo de fondo supera los $transcurridos min desde el inicio registrado.")
    }
    if (excedeLimiteFondo) {
        AvisoMedicion("El tiempo de fondo supera los $limiteTabla min sin paradas para una inmersión simple.")
    }
    CampoNumericoCierre(
        "Tiempo total de inmersión (TTI, min)", ui.minutos, vm::minutos,
        error = ReglasCierre.errorDuracion(ui.duracionIngresada),
        mostrarPendientes = mostrarPendientes, ocupado = ocupado
    )
    if (duracionValida != null) {
        if (transcurridos != null && duracionValida > transcurridos) {
            AvisoMedicion("El TTI supera los $transcurridos min desde el inicio registrado.")
        }
        if (!fondoSuperaTti && ttiEstimadoSegundos != null && duracionValida * 60L + 60 < ttiEstimadoSegundos) {
            AvisoMedicion("El TTI es más corto que la estimación para un ascenso directo desde la profundidad máxima.")
        }
    }
    MedicionDecimal(
        "Velocidad máxima de descenso (m/min)", ui.descenso, ui.descensoIngresado, vm::descenso,
        mostrarPendientes, ocupado,
        aviso = "El descenso supera la referencia de ${MedicionesInmersion.LIMITE_DESCENSO} m/min."
            .takeIf { ui.descensoIngresado?.let { it > MedicionesInmersion.LIMITE_DESCENSO } == true }
    )
    MedicionDecimal(
        "Velocidad máxima de ascenso (m/min)", ui.ascenso, ui.ascensoIngresado, vm::ascenso,
        mostrarPendientes, ocupado,
        aviso = ui.ascensoIngresado?.let {
            when {
                familiaTablas == FamiliaTablas.AMERICANA && it > maximoAscensoAmericana ->
                    "El ascenso supera la referencia de $maximoAscensoAmericana m/min."
                it > ascensoNominal -> "El ascenso supera la referencia nominal de $ascensoNominal m/min."
                else -> null
            }
        }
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
        val cierre = vm.validar()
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
private fun CampoNumericoCierre(
    etiqueta: String,
    valor: String,
    actualizar: (String) -> Unit,
    guia: String? = null,
    error: String?,
    mostrarPendientes: Boolean,
    ocupado: Boolean,
    teclado: KeyboardType = KeyboardType.Number,
    maxCaracteres: Int = if (teclado == KeyboardType.Decimal) 12 else 10
) {
    var entradaRechazada by remember(valor) { mutableStateOf<String?>(null) }
    val errorVisible = entradaRechazada ?: error?.takeIf { valor.isNotBlank() || mostrarPendientes }
    OutlinedTextField(
        value = valor,
        onValueChange = { nuevo ->
            val decimal = teclado == KeyboardType.Decimal
            val formato = if (decimal) FormatoDecimalCierre else FormatoEnteroCierre
            entradaRechazada = when {
                nuevo.isEmpty() -> null
                !formato.matches(nuevo) -> if (decimal) "Ingresa un número decimal." else "Ingresa un número entero."
                nuevo.length > maxCaracteres -> "El número ingresado es demasiado largo."
                else -> null
            }
            if (entradaRechazada == null) actualizar(nuevo)
            else if (valor.isNotEmpty()) entradaRechazada = "$entradaRechazada Se conserva el valor anterior."
        },
        label = { Text(etiqueta) },
        supportingText = (errorVisible ?: guia)?.let { mensaje -> { Text(mensaje) } },
        enabled = !ocupado,
        isError = errorVisible != null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        modifier = Modifier.fillMaxWidth()
    )
}

private val FormatoEnteroCierre = Regex("[0-9]+")
private val FormatoDecimalCierre = Regex("(?:[0-9]+(?:[.,][0-9]*)?|[.,][0-9]+)")

@Composable
private fun MedicionDecimal(
    etiqueta: String,
    valor: String,
    numero: Double?,
    actualizar: (String) -> Unit,
    mostrarPendientes: Boolean,
    ocupado: Boolean,
    aviso: String? = null
) {
    val valido = ReglasCierre.medicionPositiva(numero)
    CampoNumericoCierre(
        etiqueta, valor, actualizar,
        error = "Ingresa un número mayor que cero.".takeUnless { valido },
        mostrarPendientes = mostrarPendientes, ocupado = ocupado, teclado = KeyboardType.Decimal
    )
    if (valido && aviso != null) AvisoMedicion(aviso)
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
        mostrarPendientes = mostrarPendientes, ocupado = ocupado, maxCaracteres = 3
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
