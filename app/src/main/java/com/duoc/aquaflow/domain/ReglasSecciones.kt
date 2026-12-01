package com.duoc.aquaflow.domain

import com.duoc.aquaflow.model.*

object ReglasSecciones {
    private fun estado(declarado: EstadoSeccion, valido: Boolean) =
        if (declarado == EstadoSeccion.COMPLETA && valido) EstadoSeccion.COMPLETA else EstadoSeccion.BORRADOR

    fun apertura(a: PreChequeo) =
        if (Reglas.errorApertura(a) == null) EstadoSeccion.COMPLETA else EstadoSeccion.BORRADOR

    fun checklistCompletable(c: ChecklistFaena, buzoReservaId: String? = c.buzoReservaId): Boolean {
        val fotosAsociadas = c.fotosAsociadasPorEquipo()
        val fotosReserva = c.fotosDelBuzoReserva(buzoReservaId)
        return c.items.isNotEmpty() &&
            c.items.none { it.estado == EstadoEquipo.PENDIENTE } &&
            c.items.all { !fotosAsociadas[it.id].isNullOrBlank() &&
                (buzoReservaId == null || !fotosReserva[it.id].isNullOrBlank()) }
    }

    fun checklistHabilitaContinuidad(c: ChecklistFaena) =
        checklistCompletable(c) && c.items.none { it.estado == EstadoEquipo.NO_CUMPLE }

    fun checklist(c: ChecklistFaena?, buzoReservaId: String? = c?.buzoReservaId) = c?.let {
        estado(it.estado, checklistCompletable(it, buzoReservaId))
    } ?: EstadoSeccion.SIN_REGISTRAR

    fun ast(a: FormularioAst?) = a?.let {
        estado(it.estado, ReglasAst.error(it.tipologia, it.respuestas, it.pasos) == null)
    } ?: EstadoSeccion.SIN_REGISTRAR

    fun encuesta(e: EncuestaSalud?, buzoReservaId: String? = null): EstadoSeccion = e?.let {
        estado(
            it.estado,
            Reglas.enRango(it.sistolica, it.diastolica, it.saturacion) &&
                PREGUNTAS_SALUD.none { pregunta -> it.respuestas[pregunta] == null } &&
                (buzoReservaId == null || encuesta(it.delBuzoReserva(buzoReservaId)) == EstadoSeccion.COMPLETA)
        )
    } ?: EstadoSeccion.SIN_REGISTRAR

    fun tareas(t: ChecklistTareas?, exigirRiesgos: Boolean = true) = t?.let {
        estado(it.estado, it.items.isNotEmpty() && it.items.all { item ->
            item.descripcion.isNotBlank() && item.verificada && (!exigirRiesgos || !item.riesgos.isNullOrBlank())
        })
    } ?: EstadoSeccion.SIN_REGISTRAR

    fun estados(r: ResumenFaena, exigirRiesgos: Boolean = true): Map<String, EstadoSeccion> = linkedMapOf(
        "Apertura" to apertura(r.apertura),
        "Checklist" to (if (r.checklist != null && r.checklist.idFaena != r.apertura.id)
            EstadoSeccion.BORRADOR else checklist(r.checklist, r.apertura.buzoEmergencia?.id)),
        "AST" to ast(r.ast),
        "Encuesta de salud" to encuesta(r.encuesta, r.apertura.buzoEmergencia?.id),
        "Checklist de tareas" to tareas(r.tareas, exigirRiesgos)
    )
}
