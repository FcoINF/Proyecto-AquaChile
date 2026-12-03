package com.duoc.aquaflow.model

data class InmersionBuzoHistorial(
    val faenaId: String,
    val fecha: String,
    val centroCultivo: String,
    val estado: EstadoFaena,
    val duracionMinutos: Int?,
    val profundidadMaximaMetros: Double?,
    val observaciones: String
)

data class EstadoDiarioBuzo(
    val buzo: BuzoEjemplo,
    val fecha: String,
    val inmersionesHoy: Int,
    val minutosHoy: Int,
    val historial: List<InmersionBuzoHistorial>
) {
    val bloqueado: Boolean
        get() = !buzo.activo ||
            inmersionesHoy >= buzo.categoria.maxInmersionesDiarias ||
            minutosHoy >= buzo.categoria.maxMinutosDiarios

    val motivoBloqueo: String
        get() = buildList {
            if (!buzo.activo) add("Buzo inactivo")
            if (inmersionesHoy >= buzo.categoria.maxInmersionesDiarias) {
                add("Límite diario de inmersiones alcanzado")
            }
            if (minutosHoy >= buzo.categoria.maxMinutosDiarios) {
                add("Límite diario de minutos alcanzado")
            }
        }.joinToString(" · ")

    val detalleDiario: String
        get() = buildString {
            append(buzo.categoria.etiqueta)
            append(" · ")
            append(minutosHoy)
            append('/')
            append(buzo.categoria.maxMinutosDiarios)
            append(" min acumulados · ")
            append(inmersionesHoy)
            append('/')
            append(buzo.categoria.maxInmersionesDiarias)
            append(" inmersiones")
            append(
                if (bloqueado) {
                    " · Bloqueado: $motivoBloqueo"
                } else {
                    " · ${buzo.categoria.maxMinutosDiarios - minutosHoy} min disponibles"
                }
            )
        }
}

fun calcularEstadoDiarioBuzo(
    buzo: BuzoEjemplo,
    fecha: String,
    faenas: List<FaenaGuardada>,
    aperturaActualId: String? = null
): EstadoDiarioBuzo {
    val inmersiones = faenas.filter { faena ->
        val apertura = faena.resumen.apertura
        apertura.id != aperturaActualId &&
            apertura.buzoId == buzo.id &&
            (faena.inicio != null || faena.cierre != null)
    }

    val historial = inmersiones
        .sortedByDescending { it.cierre?.cerradoEn ?: it.inicio?.iniciadoEn ?: 0L }
        .map { faena ->
            InmersionBuzoHistorial(
                faenaId = faena.resumen.apertura.id,
                fecha = faena.resumen.apertura.fecha,
                centroCultivo = faena.resumen.apertura.centroCultivo,
                estado = faena.estado,
                duracionMinutos = faena.cierre?.duracionMinutos,
                profundidadMaximaMetros = faena.cierre?.mediciones?.profundidadMaximaMetros,
                observaciones = faena.cierre?.observaciones.orEmpty()
            )
        }
    val delDia = inmersiones.filter { it.resumen.apertura.fecha == fecha }

    return EstadoDiarioBuzo(
        buzo = buzo,
        fecha = fecha,
        inmersionesHoy = delDia.size,
        minutosHoy = delDia.sumOf { it.cierre?.duracionMinutos ?: 0 },
        historial = historial
    )
}
