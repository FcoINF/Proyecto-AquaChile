package com.duoc.aquaflow.model

// Nivel de los parámetros de salud (ficticios): alimenta el semáforo.
enum class NivelSalud(val texto: String) {
    NORMAL("Normal"),
    ATENCION("Atención"),
    CRITICO("Crítico")
}

// Todas las preguntas están redactadas en positivo: "Sí" es la respuesta segura.
val PREGUNTAS_SALUD = listOf(
    "¿Apto físicamente hoy? (Sin dolor de oídos, congestión ni barotraumas)",
    "¿Descansó adecuado y sin fatiga? (Mínimo 8 horas de sueño en pontón)",
    "¿Libre de fármacos y alcohol en las últimas 24 horas?"
)

// Encuesta ya validada. Los nombres de campo coinciden con los que la guía agrega a PreChequeo
// (sistolica, diastolica, saturacion, alertasEncuesta), así luego se copian sin traducir.
data class EncuestaSalud(
    val sistolica: Int,
    val diastolica: Int,
    val saturacion: Int,
    val alertasEncuesta: List<String>,
    val nivel: NivelSalud,
    val estado: EstadoSeccion = EstadoSeccion.COMPLETA,
    val respuestas: Map<String, Boolean?> = PREGUNTAS_SALUD.associateWith {
        it !in alertasEncuesta
    },
    val reserva: EncuestaReserva? = null
) {
    fun delBuzoReserva(id: String?): EncuestaSalud? =
        reserva?.takeIf { it.buzoId == id }?.encuesta
}

data class EncuestaReserva(val buzoId: String, val encuesta: EncuestaSalud)
