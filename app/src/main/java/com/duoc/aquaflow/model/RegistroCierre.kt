package com.duoc.aquaflow.model

data class RegistroCierre(
    val duracionMinutos: Int,
    val observaciones: String,
    val revisionSalida: Boolean,
    val cerradoPor: String = "",
    val cerradoEn: Long = 0L,
    val saludSalida: EncuestaSalud? = null,
    val mediciones: MedicionesInmersion? = null
)

enum class OrigenMedicion(val texto: String) {
    MANUAL("Registro manual"),
    CENSUS("Lectura transcrita de Census")
}

data class MedicionesInmersion(
    val tiempoFondoMinutos: Int,
    val profundidadMaximaMetros: Double,
    val descensoMaximo: Double,
    val ascensoMaximo: Double,
    val origen: OrigenMedicion
) {
    companion object {
        const val LIMITE_DESCENSO = 24
        const val LIMITE_ASCENSO = 9
    }

    val alertas: List<String>
        get() = buildList {
            if (descensoMaximo > LIMITE_DESCENSO) add("Descenso de $descensoMaximo m/min (superó $LIMITE_DESCENSO m/min)")
            if (ascensoMaximo > LIMITE_ASCENSO) add("Ascenso de $ascensoMaximo m/min (superó $LIMITE_ASCENSO m/min)")
        }
}
