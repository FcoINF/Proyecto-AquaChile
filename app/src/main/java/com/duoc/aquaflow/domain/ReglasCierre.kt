package com.duoc.aquaflow.domain

import com.duoc.aquaflow.model.*

object ReglasCierre {
    fun minutosTranscurridos(inicioEn: Long, cierreEn: Long): Int? {
        if (inicioEn <= 0 || cierreEn <= inicioEn) return null
        val minutos = 1 + (cierreEn - inicioEn - 1) / 60_000
        return minutos.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    fun errorDuracion(duracion: Int?): String? = when {
        duracion == null || duracion <= 0 -> "Ingresa la duración de la inmersión en minutos enteros mayores que cero."
        else -> null
    }

    fun errorTiempoFondo(fondo: Int?): String? = when {
        fondo == null || fondo <= 0 -> "Ingresa el tiempo de fondo en minutos enteros mayores que cero."
        else -> null
    }

    fun medicionPositiva(valor: Double?): Boolean = valor != null && valor.isFinite() && valor > 0

    fun errorCampos(
        duracion: Int?,
        observaciones: String,
        revisionSalida: Boolean
    ): String? =
        errorDuracion(duracion) ?: when {
            observaciones.isBlank() -> "Registra las observaciones de salida. Indica si no hubo novedades."
            observaciones.length > 1000 -> "Las observaciones admiten hasta 1000 caracteres."
            !revisionSalida -> "Confirma que se realizó la revisión de salida."
            else -> null
        }

    fun errorMediciones(mediciones: MedicionesInmersion?): String? {
        if (mediciones == null) return "Completa las mediciones de la inmersión y selecciona su origen."
        return errorTiempoFondo(mediciones.tiempoFondoMinutos)
            ?: "Ingresa valores positivos para la profundidad y las velocidades.".takeIf {
                !medicionPositiva(mediciones.profundidadMaximaMetros) ||
                    !medicionPositiva(mediciones.descensoMaximo) || !medicionPositiva(mediciones.ascensoMaximo)
            }
    }

    fun puedeIniciar(faena: FaenaGuardada, usuario: Usuario) =
        faena.decision?.decision == Decision.AUTORIZADA && faena.inicio == null && faena.cierre == null && propietario(faena, usuario)

    fun puedeCerrar(faena: FaenaGuardada, usuario: Usuario) =
        faena.decision?.decision == Decision.AUTORIZADA && faena.inicio != null && faena.cierre == null && propietario(faena, usuario)

    fun bloqueoCritico(resumen: ResumenFaena): String? =
        "Cierre bloqueado: el expediente registra una condición crítica."
            .takeIf { ReglasDecision.evaluar(resumen).resultado == ResultadoFaena.REQUIERE_REVISION }

    private fun propietario(faena: FaenaGuardada, usuario: Usuario) =
        usuario.rol == Rol.SUPERVISOR && faena.resumen.apertura.supervisorACargo == usuario.nombre
}
