package com.duoc.aquaflow.model

data class PreChequeo(
    val id: String = "",
    val centroCultivo: String = "",
    val fecha: String = "",
    val hora: String = "",
    val buzoAsignado: String = "",
    val supervisorACargo: String = "",
    val condicionesListas: Boolean = false,
    // null = sin responder; false = el usuario respondió "No".
    val embarcacionLista: Boolean? = null,
    val comunicacionesOperativas: Boolean? = null,
    val centroId: String = if (centroCultivo.isBlank()) "" else "LEGACY-CENTRO",
    val buzoId: String = if (buzoAsignado.isBlank()) "" else "LEGACY-BUZO",
    val edadBuzo: Int = 35,
    val imcBuzo: Double = 24.0,
    val examenPreocupacionalVigente: Boolean? = true,
    val vigenciaExamenPreocupacional: String = "31/12/2099",
    val puntajeCalbuco: Int? = 100,
    val testEsfuerzoVigente: Boolean? = true,
    val vigenciaTestEsfuerzo: String = "31/12/2099",
    val buzoEmergenciaDisponible: Boolean? = true,
    val meteorologia: CondicionesMaritimas? = null,
    val buzoEmergencia: FichaBuzo? = null,
    val categoria: CategoriaBuzo = CategoriaBuzo.BASICO_MARISCADOR
) {
    val fichaBuzo: FichaBuzo
        get() = FichaBuzo(
            buzoId, buzoAsignado, edadBuzo, imcBuzo, examenPreocupacionalVigente,
            vigenciaExamenPreocupacional, puntajeCalbuco, testEsfuerzoVigente, vigenciaTestEsfuerzo, categoria
        )

    fun conFichaBuzo(ficha: FichaBuzo) = copy(
        buzoId = ficha.id,
        buzoAsignado = ficha.nombre,
        edadBuzo = ficha.edad,
        imcBuzo = ficha.imc,
        examenPreocupacionalVigente = ficha.examenPreocupacionalVigente,
        vigenciaExamenPreocupacional = ficha.vigenciaExamenPreocupacional,
        puntajeCalbuco = ficha.puntajeCalbuco,
        testEsfuerzoVigente = ficha.testEsfuerzoVigente,
        vigenciaTestEsfuerzo = ficha.vigenciaTestEsfuerzo,
        categoria = ficha.categoria
    )
}

data class FichaBuzo(
    val id: String = "",
    val nombre: String = "",
    val edad: Int = 0,
    val imc: Double = 0.0,
    val examenPreocupacionalVigente: Boolean? = null,
    val vigenciaExamenPreocupacional: String = "",
    val puntajeCalbuco: Int? = null,
    val testEsfuerzoVigente: Boolean? = null,
    val vigenciaTestEsfuerzo: String = "",
    val categoria: CategoriaBuzo = CategoriaBuzo.BASICO_MARISCADOR
)
