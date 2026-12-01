package com.duoc.aquaflow.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.duoc.aquaflow.model.EstadoSeccion
import androidx.lifecycle.ViewModel
import com.duoc.aquaflow.data.local.FaenaCodec
import com.duoc.aquaflow.model.ChecklistFaena
import com.duoc.aquaflow.model.EstadoEquipo
import com.duoc.aquaflow.model.ItemEquipamiento
import com.duoc.aquaflow.model.MetadatosFoto
import com.duoc.aquaflow.model.fotosAsociadasPorEquipo
import com.duoc.aquaflow.domain.ReglasSecciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ChecklistUiState(
    val items: List<ItemEquipamiento> = emptyList(),
    val fotos: List<String> = emptyList(),
    val fotosPorEquipo: Map<String, String> = emptyMap(),
    val pendiente: String? = null,
    val pendienteEquipoId: String? = null,
    val error: String? = null,
    val metadatosPorFoto: Map<String, MetadatosFoto> = emptyMap(),
    val buzoReservaId: String? = null,
    val fotosReservaPorEquipo: Map<String, String> = emptyMap(),
    val pendienteReserva: Boolean = false
)

class ChecklistViewModel(private val saved: SavedStateHandle) : ViewModel() {
    private val restaurado = saved.get<String>("checklist")?.let(FaenaCodec::checklistDesde)
    private val _ui = MutableStateFlow(ChecklistUiState(
        items = restaurado?.items.orEmpty(), fotos = restaurado?.fotosEvidencia.orEmpty(),
        fotosPorEquipo = restaurado?.fotosAsociadasPorEquipo().orEmpty(),
        pendiente = saved["pendiente"], pendienteEquipoId = saved["pendienteEquipoId"],
        metadatosPorFoto = restaurado?.metadatosPorFoto.orEmpty(),
        buzoReservaId = restaurado?.buzoReservaId,
        fotosReservaPorEquipo = restaurado?.fotosReservaPorEquipo.orEmpty(),
        pendienteReserva = saved["pendienteReserva"] ?: false
    ))
    val ui = _ui.asStateFlow()
    private var id = restaurado?.idFaena.orEmpty()

    fun cargar(faenaId: String, inicial: ChecklistFaena?) {
        if (id == faenaId) return
        id = faenaId
        val restaurar = saved.get<String>("faena") == id
        val items = inicial?.items?.takeIf { it.isNotEmpty() } ?: listOf(
            ItemEquipamiento(
                id = "1",
                titulo = "Maleta de Suministro de Aire",
                descripcion = "Verificación de manifold, válvulas de alivio, manómetro análogo y presurización de línea de alimentación principal.",
                categoria = "EQUIPO 01 • SUMINISTRO PRIMARIO",
                badge = "FOTO OBLIGATORIA"
            ),
            ItemEquipamiento(
                id = "2",
                titulo = "Filtros del Compresor",
                descripcion = "Test de CO/CO2 con tubo colorimétrico OK. Purgas automáticas drenadas y banco presurizado.",
                categoria = "EQUIPO 02 • COMPRESOR",
                badge = "FOTO OBLIGATORIA"
            ),
            ItemEquipamiento(
                id = "3",
                titulo = "Aletas y Equipamiento Personal",
                descripcion = "Prueba de tirantes de aletas, ensamble de hebillas y estanqueidad de traje seco/casco KMB.",
                categoria = "EQUIPO 03 • INDIVIDUAL BUZO",
                badge = "FOTO OBLIGATORIA"
            ),
            ItemEquipamiento(
                id = "4",
                titulo = "Dispositivo Census",
                descripcion = "Consola de monitoreo de profundidad, velocidad de ascenso/descenso y telemetría de inmersión conectada.",
                categoria = "EQUIPO 04 • MONITOREO Y CONTROL",
                badge = "FOTO OBLIGATORIA"
            )
        )
        val estados = if (restaurar) saved.get<ArrayList<String>>("estados") else null
        val fuente = if (restaurar) restaurado else inicial
        _ui.value = ChecklistUiState(
            items = items.mapIndexed { i, item ->
                item.copy(estado = estados?.getOrNull(i)?.let { valor ->
                    EstadoEquipo.entries.find { it.name == valor }
                } ?: item.estado)
            },
            fotos = fuente?.fotosEvidencia.orEmpty(),
            fotosPorEquipo = fuente?.fotosAsociadasPorEquipo().orEmpty(),
            pendiente = if (restaurar) saved["pendiente"] else null,
            pendienteEquipoId = if (restaurar) saved["pendienteEquipoId"] else null,
            metadatosPorFoto = fuente?.metadatosPorFoto.orEmpty(),
            buzoReservaId = fuente?.buzoReservaId,
            fotosReservaPorEquipo = fuente?.fotosReservaPorEquipo.orEmpty(),
            pendienteReserva = restaurar && saved.get<Boolean>("pendienteReserva") == true
        )
        conservar()
    }

    fun asignarReserva(buzoId: String?) {
        val actual = _ui.value
        if (buzoId == actual.buzoReservaId) return
        val anteriores = actual.fotosReservaPorEquipo.values.toSet()
        _ui.value = actual.copy(
            buzoReservaId = buzoId, fotosReservaPorEquipo = emptyMap(),
            fotos = actual.fotos.filterNot { it in anteriores },
            metadatosPorFoto = actual.metadatosPorFoto - anteriores,
            pendienteEquipoId = actual.pendienteEquipoId.takeUnless { actual.pendienteReserva }
        )
        conservar()
    }

    fun cambiarEstado(itemId: String, estado: EstadoEquipo) {
        _ui.value = _ui.value.copy(items = _ui.value.items.map {
            if (it.id == itemId) it.copy(estado = estado) else it
        }, error = null)
        conservar()
    }

    fun prepararFoto(itemId: String, uri: String, reserva: Boolean = false) {
        require(_ui.value.items.any { it.id == itemId }) { "El equipo no pertenece al checklist." }
        require(!reserva || _ui.value.buzoReservaId != null)
        _ui.value = _ui.value.copy(pendiente = uri, pendienteEquipoId = itemId, pendienteReserva = reserva, error = null)
        conservar()
    }

    fun prepararFoto(uri: String) {
        val itemId = _ui.value.items.firstOrNull { it.id !in _ui.value.fotosPorEquipo }?.id
            ?: _ui.value.items.firstOrNull()?.id
            ?: return
        prepararFoto(itemId, uri)
    }

    fun terminarFoto(exito: Boolean, responsable: String = "") {
        val actual = _ui.value
        val itemId = actual.pendienteEquipoId
        val captura = actual.pendiente?.takeIf { exito && itemId != null }
        val titular = if (captura != null && itemId != null && !actual.pendienteReserva)
            actual.fotosPorEquipo + (itemId to captura) else actual.fotosPorEquipo
        val reserva = if (captura != null && itemId != null && actual.pendienteReserva)
            actual.fotosReservaPorEquipo + (itemId to captura) else actual.fotosReservaPorEquipo
        val fotos = (titular.values + reserva.values).distinct()
        val anteriores = actual.metadatosPorFoto.filterKeys { it in fotos }
        val metadatos = if (captura != null)
            anteriores + (captura to MetadatosFoto(System.currentTimeMillis(), responsable)) else anteriores
        _ui.value = actual.copy(
            pendiente = null,
            pendienteEquipoId = null,
            pendienteReserva = false,
            fotosPorEquipo = titular,
            fotosReservaPorEquipo = reserva,
            fotos = fotos,
            metadatosPorFoto = metadatos,
            error = if (exito) null else "No se guardó una fotografía. Puedes intentarlo nuevamente."
        )
        conservar()
    }

    fun errorCamara() {
        terminarFoto(false)
        _ui.value = _ui.value.copy(error = "No se pudo abrir la cámara. Comprueba que haya una aplicación de cámara disponible.")
    }

    fun quitarFoto(uri: String) {
        val actual = _ui.value
        _ui.value = actual.copy(
            fotos = actual.fotos.filterNot { it == uri },
            fotosPorEquipo = actual.fotosPorEquipo.filterValues { it != uri },
            fotosReservaPorEquipo = actual.fotosReservaPorEquipo.filterValues { it != uri },
            error = null, metadatosPorFoto = actual.metadatosPorFoto - uri
        )
        conservar()
    }

    fun guardar(): ChecklistFaena? {
        if (_ui.value.items.isEmpty() || _ui.value.items.any { it.estado == EstadoEquipo.PENDIENTE }) {
            _ui.value = _ui.value.copy(error = "Revisa todos los equipos antes de continuar.")
            return null
        }
        val noCumplen = _ui.value.items.filter { it.estado == EstadoEquipo.NO_CUMPLE }
        if (noCumplen.isNotEmpty()) {
            _ui.value = _ui.value.copy(
                error = "Bloqueo de seguridad: ${noCumplen.joinToString { it.titulo }} no cumple. Una fotografía no corrige un equipo crítico en rojo."
            )
            return null
        }
        val equiposSinFoto = _ui.value.items.filter { _ui.value.fotosPorEquipo[it.id].isNullOrBlank() }
        if (equiposSinFoto.isNotEmpty()) {
            _ui.value = _ui.value.copy(
                error = "Falta una foto asociada a: ${equiposSinFoto.joinToString { it.titulo }}."
            )
            return null
        }
        val actual = _ui.value
        if (actual.buzoReservaId != null && actual.items.any { actual.fotosReservaPorEquipo[it.id].isNullOrBlank() }) {
            _ui.value = actual.copy(error = "Captura la evidencia del buzo de reserva para cada equipo.")
            return null
        }
        val checklist = checklist(EstadoSeccion.COMPLETA)
        check(ReglasSecciones.checklistHabilitaContinuidad(checklist)) { "El checklist crítico no puede completarse." }
        return checklist
    }

    fun borrador(): ChecklistFaena = checklist(EstadoSeccion.BORRADOR)

    private fun checklist(estado: EstadoSeccion) = ChecklistFaena(
        id, _ui.value.items, _ui.value.fotos, estado, _ui.value.fotosPorEquipo, _ui.value.metadatosPorFoto,
        _ui.value.buzoReservaId, _ui.value.fotosReservaPorEquipo.takeIf { _ui.value.buzoReservaId != null }
    )

    private fun conservar() {
        saved["checklist"] = FaenaCodec.checklistATexto(checklist(EstadoSeccion.COMPLETA))
        saved["faena"] = id
        saved["estados"] = ArrayList(_ui.value.items.map { it.estado.name })
        saved["fotos"] = ArrayList(_ui.value.fotos)
        saved["pendiente"] = _ui.value.pendiente
        saved["pendienteEquipoId"] = _ui.value.pendienteEquipoId
        saved["pendienteReserva"] = _ui.value.pendienteReserva
    }
}
