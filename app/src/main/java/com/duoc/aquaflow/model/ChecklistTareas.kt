package com.duoc.aquaflow.model

const val MAX_CARACTERES_RIESGOS_TAREA = 500

data class TareaFaena(
    val descripcion: String,
    val verificada: Boolean = false,
    val riesgos: String? = null
)
data class ChecklistTareas(val items: List<TareaFaena>, val estado: EstadoSeccion = EstadoSeccion.COMPLETA)
data class RegistroInicio(val iniciadoPor: String, val iniciadoEn: Long)
