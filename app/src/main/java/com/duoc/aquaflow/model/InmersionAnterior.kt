package com.duoc.aquaflow.model

enum class FamiliaTablas(val titulo: String, val pagina: Int) {
    AMERICANA("Americana", 2),
    ESPANOLA("Española", 39)
}

data class InmersionAnterior(
    val faenaId: String,
    val centro: String,
    val cierreRegistradoEn: Long,
    val mediciones: MedicionesInmersion?
)
