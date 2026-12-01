package com.duoc.aquaflow.data.repository

import com.duoc.aquaflow.data.local.AperturaEntity
import com.duoc.aquaflow.data.local.FaenaCodec
import com.duoc.aquaflow.data.local.PreChequeoDao
import com.duoc.aquaflow.domain.ReglasCierre
import com.duoc.aquaflow.domain.ReglasPanel
import com.duoc.aquaflow.model.RegistroCierre
import com.duoc.aquaflow.model.ChecklistFaena
import com.duoc.aquaflow.model.EncuestaSalud
import com.duoc.aquaflow.model.FaenaGuardada
import com.duoc.aquaflow.model.FormularioAst
import com.duoc.aquaflow.model.IntentoBloqueado
import com.duoc.aquaflow.model.InmersionAnterior
import com.duoc.aquaflow.model.PreChequeo
import com.duoc.aquaflow.model.RegistroDecision
import com.duoc.aquaflow.model.ResumenFaena
import com.duoc.aquaflow.model.Rol
import com.duoc.aquaflow.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

interface BorradoresApertura {
    suspend fun guardar(apertura: PreChequeo)
    suspend fun actualizarAperturaDesdeResumen(apertura: PreChequeo) = guardar(apertura)
    suspend fun registrarBloqueo(apertura: PreChequeo, intento: IntentoBloqueado) = Unit
    suspend fun recuperar(supervisor: String): PreChequeo?
    suspend fun recuperarFaena(supervisor: String): FaenaGuardada? =
        recuperar(supervisor)?.let { FaenaGuardada(ResumenFaena(it, null, null, null)) }
    suspend fun recuperarFaenaPorId(id: String): FaenaGuardada? = null
}

// Guarda cada sección de la faena a medida que el supervisor la completa.
interface RegistroFaena {
    suspend fun guardarTareas(id: String, tareas: com.duoc.aquaflow.model.ChecklistTareas)
    suspend fun guardarChecklist(id: String, checklist: ChecklistFaena)
    suspend fun guardarAst(id: String, ast: FormularioAst)
    suspend fun guardarEncuesta(id: String, encuesta: EncuestaSalud)
    suspend fun guardarDecision(id: String, decision: RegistroDecision)
    suspend fun auditarAutorizacion(id: String, motivo: String, usuario: Usuario) = Unit
    suspend fun decidir(id: String, decision: RegistroDecision, usuario: Usuario) {
        require(usuario.rol == Rol.JEFE) { "Solo la jefatura puede decidir." }
        guardarDecision(id, decision.copy(decididoPor = usuario.nombre))
    }
}

interface CierreFaenas {
    suspend fun iniciar(id: String, usuario: Usuario)
    suspend fun cerrar(id: String, cierre: RegistroCierre, usuario: Usuario)
}

interface ConsultaAperturas {
    fun observar(usuario: Usuario): Flow<List<PreChequeo>>
    fun observarDetalle(id: String, usuario: Usuario): Flow<PreChequeo?>

    // Por defecto solo hay aperturas (sin secciones ni decisión). El repositorio real lo reemplaza.
    fun observarFaenas(usuario: Usuario): Flow<List<FaenaGuardada>> =
        observar(usuario).map { lista -> lista.map { it.comoFaenaSinSecciones() } }

    fun observarFaena(id: String, usuario: Usuario): Flow<FaenaGuardada?> =
        observarDetalle(id, usuario).map { it?.comoFaenaSinSecciones() }
}

private fun PreChequeo.comoFaenaSinSecciones() =
    FaenaGuardada(ResumenFaena(apertura = this, checklist = null, ast = null, encuesta = null))

class PreChequeoRepository(private val dao: PreChequeoDao) :
    BorradoresApertura, ConsultaAperturas, RegistroFaena, CierreFaenas {

    fun observarUltimaInmersion(apertura: PreChequeo, usuario: Usuario): Flow<InmersionAnterior?> {
        if (usuario.rol != Rol.SUPERVISOR || apertura.buzoId.isBlank() || apertura.buzoId == "LEGACY-BUZO") {
            return flowOf(null)
        }
        return dao.observarCierresDelBuzo(apertura.buzoId, usuario.nombre, apertura.id).map { cierres ->
            cierres.mapNotNull { fila ->
                FaenaCodec.cierreDesde(fila.cierreJson)?.let { cierre ->
                    InmersionAnterior(fila.id, fila.centroCultivo, cierre.cerradoEn, cierre.mediciones)
                }
            }.maxByOrNull { it.cierreRegistradoEn }
        }
    }

    // Si la apertura no cambió, conserva las secciones ya guardadas. Si cambió, quedan en blanco:
    // es la misma regla que aplica FaenaViewModel en pantalla al editar la apertura.
    // La comparación incluye las condiciones iniciales persistidas.
    override suspend fun guardar(apertura: PreChequeo) {
        require(apertura.id.isNotBlank() && apertura.supervisorACargo.isNotBlank())
        val nueva = AperturaEntity.desde(apertura, System.currentTimeMillis())
        dao.guardarBorrador(nueva)
    }

    override suspend fun actualizarAperturaDesdeResumen(apertura: PreChequeo) {
        dao.guardarBorrador(AperturaEntity.desde(apertura, System.currentTimeMillis()), editarDesdeResumen = true)
    }

    override suspend fun recuperar(supervisor: String): PreChequeo? =
        dao.ultimaApertura(supervisor)?.aModelo()

    override suspend fun registrarBloqueo(apertura: PreChequeo, intento: IntentoBloqueado) {
        require(apertura.id.isNotBlank() && apertura.supervisorACargo == intento.responsable)
        dao.registrarBloqueo(AperturaEntity.desde(apertura, intento.fecha), intento)
    }

    override suspend fun recuperarFaena(supervisor: String): FaenaGuardada? =
        dao.ultimaApertura(supervisor)?.aFaena()

    override suspend fun recuperarFaenaPorId(id: String): FaenaGuardada? =
        dao.buscar(id)?.aFaena()

    suspend fun eliminarBorrador(id: String, usuario: Usuario) {
        require(usuario.rol == Rol.SUPERVISOR) { "Solo el supervisor puede eliminar sus borradores." }
        dao.eliminarBorrador(id, usuario.nombre)
    }

    override suspend fun guardarChecklist(id: String, checklist: ChecklistFaena) {
        require(id == checklist.idFaena) { "El checklist no corresponde a la faena." }
        check(dao.guardarChecklist(id, FaenaCodec.checklistATexto(checklist), System.currentTimeMillis()) == 1) {
            "La faena no existe o ya fue decidida."
        }
    }
    override suspend fun guardarAst(id: String, ast: FormularioAst) {
        check(dao.guardarAst(id, FaenaCodec.astATexto(ast), System.currentTimeMillis()) == 1) {
            "La faena no existe o ya fue decidida."
        }
    }
    override suspend fun guardarEncuesta(id: String, encuesta: EncuestaSalud) {
        check(dao.guardarEncuesta(id, FaenaCodec.encuestaATexto(encuesta), System.currentTimeMillis()) == 1) {
            "La faena no existe o ya fue decidida."
        }
    }
    override suspend fun decidir(id: String, decision: RegistroDecision, usuario: Usuario) {
        require(usuario.rol == Rol.JEFE) { "Solo la jefatura puede decidir." }
        guardarDecision(id, decision.copy(decididoPor = usuario.nombre, motivo = decision.motivo.trim()))
    }

    override suspend fun guardarDecision(id: String, decision: RegistroDecision) {
        val error = dao.guardarDecisionValidada(id, decision)
        require(error == null) { error.orEmpty() }
    }

    override suspend fun auditarAutorizacion(id: String, motivo: String, usuario: Usuario) {
        require(usuario.rol == Rol.JEFE) { "Solo la jefatura puede decidir." }
        dao.guardarDecisionValidada(id, RegistroDecision(
            com.duoc.aquaflow.model.Decision.AUTORIZADA, motivo.trim(), usuario.nombre
        ), soloAuditar = true)
    }

    override suspend fun iniciar(id: String, usuario: Usuario) = dao.iniciarValidada(id, usuario)

    override suspend fun cerrar(id: String, cierre: RegistroCierre, usuario: Usuario) =
        dao.cerrarValidada(id, cierre, usuario)

    override suspend fun guardarTareas(id: String, tareas: com.duoc.aquaflow.model.ChecklistTareas) {
        check(dao.guardarTareas(id, FaenaCodec.tareasATexto(tareas), System.currentTimeMillis()) == 1) {
            "La faena no existe o ya fue decidida."
        }
    }

    override fun observar(usuario: Usuario): Flow<List<PreChequeo>> =
        dao.observarAperturas(supervisorVisible(usuario)).map { lista -> lista.map { it.aModelo() } }

    override fun observarDetalle(id: String, usuario: Usuario): Flow<PreChequeo?> =
        dao.observarApertura(id, supervisorVisible(usuario)).map { it?.aModelo() }

    override fun observarFaenas(usuario: Usuario): Flow<List<FaenaGuardada>> =
        dao.observarAperturas(supervisorVisible(usuario)).map { lista ->
            lista.map { it.aFaena() }.filter { ReglasPanel.visible(it, usuario.rol) }
        }

    override fun observarFaena(id: String, usuario: Usuario): Flow<FaenaGuardada?> =
        dao.observarApertura(id, supervisorVisible(usuario)).map {
            it?.aFaena()?.takeIf { faena -> ReglasPanel.visible(faena, usuario.rol) }
        }

    private fun supervisorVisible(usuario: Usuario): String? = when (usuario.rol) {
        Rol.JEFE -> null
        Rol.SUPERVISOR -> usuario.nombre
    }
}
