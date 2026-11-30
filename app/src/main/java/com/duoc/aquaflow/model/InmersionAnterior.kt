package com.duoc.aquaflow.model

enum class FamiliaTablas(val titulo: String, val pagina: Int, val tablaSinParadas: String) {
    AMERICANA("Americana", 2, "Tabla I"),
    ESPANOLA("Española", 39, "Tabla III")
}

data class InmersionAnterior(
    val faenaId: String,
    val centro: String,
    val cierreRegistradoEn: Long,
    val mediciones: MedicionesInmersion?
)
