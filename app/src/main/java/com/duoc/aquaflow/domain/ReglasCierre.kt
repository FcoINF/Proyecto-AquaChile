package com.duoc.aquaflow.domain

import com.duoc.aquaflow.model.*

object ReglasCierre {
    fun maximoDuracion(inicioEn: Long, cierreEn: Long): Int {
        if (inicioEn <= 0 || cierreEn <= inicioEn) return 0
        val minutos = 1 + (cierreEn - inicioEn - 1) / 60_000
        return minutos.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    fun errorDuracion(duracion: Int?, maximoMinutos: Int? = null): String? = when {
        duracion == null || duracion <= 0 -> "Ingresa la duración de la inmersión en minutos enteros mayores que cero."
        maximoMinutos == 0 -> "Verifica la hora del dispositivo y el inicio registrado de la inmersión."
        maximoMinutos != null && duracion > maximoMinutos ->
            "La duración no puede superar los $maximoMinutos min disponibles desde el inicio registrado."
        else -> null
    }

    fun errorTiempoFondo(fondo: Int?, duracion: Int?): String? = when {
        fondo == null || fondo <= 0 -> "Ingresa el tiempo de fondo en minutos enteros mayores que cero."
        duracion != null && fondo > duracion -> "El tiempo de fondo no puede superar la duración total."
        else -> null
    }

    fun medicionPositiva(valor: Double?): Boolean = valor != null && valor.isFinite() && valor > 0

    fun errorCampos(
        duracion: Int?,
        observaciones: String,
        revisionSalida: Boolean,
        maximoMinutos: Int? = null
    ): String? =
        errorDuracion(duracion, maximoMinutos) ?: when {
            observaciones.isBlank() -> "Registra las observaciones de salida. Indica si no hubo novedades."
            observaciones.length > 1000 -> "Las observaciones admiten hasta 1000 caracteres."
            !revisionSalida -> "Confirma que se realizó la revisión de salida."
            else -> null
        }

    fun errorMediciones(mediciones: MedicionesInmersion?, duracion: Int): String? {
        if (mediciones == null) return "Completa las mediciones de la inmersión y selecciona su origen."
        return errorTiempoFondo(mediciones.tiempoFondoMinutos, duracion)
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
