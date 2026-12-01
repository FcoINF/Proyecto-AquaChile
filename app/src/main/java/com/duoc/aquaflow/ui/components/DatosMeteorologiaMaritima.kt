package com.duoc.aquaflow.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.duoc.aquaflow.model.CondicionesMaritimas
import com.duoc.aquaflow.model.PREGUNTA_AST_CONDICIONES
import com.duoc.aquaflow.model.PREGUNTAS_AST
import com.duoc.aquaflow.model.ResumenFaena
import com.duoc.aquaflow.ui.theme.AquaAmbarEstado
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AlertasMeteorologicas(resumen: ResumenFaena, clima: CondicionesMaritimas?) {
    val respuesta = resumen.ast?.respuestas?.getOrNull(PREGUNTAS_AST.indexOf(PREGUNTA_AST_CONDICIONES))
    val alerta = when {
        respuesta == false -> "Alerta: el AST registró condiciones ambientales no aptas."
        !resumen.apertura.condicionesListas -> "Atención: falta verificar las condiciones en terreno."
        clima?.alturaOla == null -> "Atención: no hay datos de oleaje para contrastar con la verificación en terreno."
        else -> null
    }
    if (alerta != null) {
        Text(
            alerta,
            style = MaterialTheme.typography.bodyMedium,
            color = if (respuesta == false) MaterialTheme.colorScheme.error else AquaAmbarEstado
        )
    }
}

@Composable
fun DatosMeteorologiaMaritima(
    clima: CondicionesMaritimas,
    campo: @Composable (String, String) -> Unit = { etiqueta, valor ->
        Text(
            "$etiqueta: $valor",
            style = if (etiqueta == "Hora del modelo" || etiqueta == "Consulta")
                MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge
        )
    }
) {
    val locale = Locale.forLanguageTag("es-CL")
    val formato = SimpleDateFormat("dd/MM/yyyy HH:mm z", locale)
    val numero = NumberFormat.getNumberInstance(locale)
    fun medida(valor: Double?, unidad: String) =
        valor?.let { "${numero.format(it)} $unidad" } ?: "Sin datos"

    campo("Oleaje", medida(clima.alturaOla, "m"))
    campo("Período", medida(clima.periodoOla, "s"))
    campo("Dirección", medida(clima.direccionOla, "°"))
    campo("Temperatura superficial", medida(clima.temperaturaSuperficial, "°C"))
    campo("Hora del modelo", formato.format(Date(clima.horaModelo)))
    campo("Consulta", formato.format(Date(clima.consultadaEn)))
}
