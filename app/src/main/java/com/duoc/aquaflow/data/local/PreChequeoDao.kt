package com.duoc.aquaflow.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import com.duoc.aquaflow.domain.ReglasDecision
import com.duoc.aquaflow.model.RegistroDecision
import com.duoc.aquaflow.model.IntentoBloqueado
import com.duoc.aquaflow.model.Decision
import com.duoc.aquaflow.model.ResultadoFaena

data class CierreDelBuzo(val id: String, val centroCultivo: String, val cierreJson: String)

@Dao
interface PreChequeoDao {
    @Upsert
    suspend fun guardar(apertura: AperturaEntity)

    @Transaction
    suspend fun guardarBorrador(nueva: AperturaEntity, editarDesdeResumen: Boolean = false) {
        val previa = buscar(nueva.id)
        check(previa?.decisionJson == null) { "La faena ya fue decidida; consulta su historial." }
        if (editarDesdeResumen) {
            check(previa != null && previa.centroId == nueva.centroId && previa.buzoId == nueva.buzoId) {
                "El centro o el buzo cambiaron. Vuelve a abrir el resumen."
            }
        }
        guardar(if (previa != null && (editarDesdeResumen || previa.mismosDatosQue(nueva))) nueva.copy(
            checklistJson = previa.checklistJson, astJson = previa.astJson,
            encuestaJson = previa.encuestaJson, tareasJson = previa.tareasJson,
            intentosBloqueadosJson = previa.intentosBloqueadosJson, planInmersionJson = previa.planInmersionJson
        ) else nueva.copy(intentosBloqueadosJson = previa?.intentosBloqueadosJson ?: "[]"))
    }

    @Query("SELECT * FROM aperturas WHERE id = :id")
    suspend fun buscar(id: String): AperturaEntity?

    @Transaction
    suspend fun eliminarBorrador(id: String, supervisor: String) {
        val fila = buscar(id) ?: return
        check(fila.supervisorACargo == supervisor && fila.decisionJson == null &&
            ReglasDecision.faltantes(fila.aFaena().resumen).isNotEmpty()) {
            "La faena ya no está disponible como borrador."
        }
        eliminarApertura(id)
    }

    @Query("DELETE FROM aperturas WHERE id = :id")
    suspend fun eliminarApertura(id: String)

    @Query("SELECT * FROM aperturas WHERE supervisorACargo = :supervisor ORDER BY actualizadoEn DESC, id DESC LIMIT 1")
    suspend fun ultimaApertura(supervisor: String): AperturaEntity?

    // null permite consultar todas; un supervisor solo consulta sus aperturas.
    @Query("SELECT * FROM aperturas WHERE (:supervisor IS NULL OR supervisorACargo = :supervisor) ORDER BY actualizadoEn DESC, id DESC")
    fun observarAperturas(supervisor: String?): Flow<List<AperturaEntity>>

    @Query("SELECT * FROM aperturas WHERE id = :id AND (:supervisor IS NULL OR supervisorACargo = :supervisor)")
    fun observarApertura(id: String, supervisor: String?): Flow<AperturaEntity?>

    // Cada sección se actualiza por separado: guardar el checklist no pisa el AST ni la salud.
    @Query("UPDATE aperturas SET checklistJson = :json, actualizadoEn = :ahora WHERE id = :id AND decisionJson IS NULL")
    suspend fun guardarChecklist(id: String, json: String, ahora: Long): Int

    @Query("UPDATE aperturas SET astJson = :json, actualizadoEn = :ahora WHERE id = :id AND decisionJson IS NULL")
    suspend fun guardarAst(id: String, json: String, ahora: Long): Int

    @Query("UPDATE aperturas SET encuestaJson = :json, actualizadoEn = :ahora WHERE id = :id AND decisionJson IS NULL")
    suspend fun guardarEncuesta(id: String, json: String, ahora: Long): Int

    @Query("UPDATE aperturas SET tareasJson = :json, actualizadoEn = :ahora WHERE id = :id AND decisionJson IS NULL")
    suspend fun guardarTareas(id: String, json: String, ahora: Long): Int

    @Query("SELECT id, centroCultivo, cierreJson FROM aperturas WHERE buzoId = :buzo AND supervisorACargo = :supervisor AND id != :actual AND cierreJson IS NOT NULL")
    fun observarCierresDelBuzo(buzo: String, supervisor: String, actual: String): Flow<List<CierreDelBuzo>>

    @Transaction
    suspend fun iniciarValidada(id: String, usuario: com.duoc.aquaflow.model.Usuario) {
        val fila = checkNotNull(buscar(id)) { "La faena no existe." }
        val faena = fila.aFaena()
        check(com.duoc.aquaflow.domain.ReglasCierre.puedeIniciar(faena, usuario)) {
            "Solo el supervisor propietario puede iniciar una faena autorizada, una vez."
        }
        // Una faena ya autorizada puede haberse registrado antes del requisito de riesgos por tarea.
        check(ReglasDecision.faltantes(faena.resumen, exigirRiesgos = false).isEmpty()) { "El expediente está incompleto." }
        check(ReglasDecision.evaluar(faena.resumen).resultado != ResultadoFaena.REQUIERE_REVISION) {
            "El expediente presenta un bloqueo crítico."
        }
        val ahora = System.currentTimeMillis()
        guardar(fila.copy(inicioJson = FaenaCodec.inicioATexto(com.duoc.aquaflow.model.RegistroInicio(usuario.nombre, ahora)), actualizadoEn = ahora))
    }

    @Transaction
    suspend fun cerrarValidada(id: String, cierre: com.duoc.aquaflow.model.RegistroCierre, usuario: com.duoc.aquaflow.model.Usuario) {
        val fila = checkNotNull(buscar(id)) { "La faena no existe." }
        val faena = fila.aFaena()
        check(com.duoc.aquaflow.domain.ReglasCierre.puedeCerrar(faena, usuario)) {
            "Solo el supervisor propietario puede cerrar una faena en ejecución, una vez."
        }
        val ahora = System.currentTimeMillis()
        val error = com.duoc.aquaflow.domain.ReglasCierre.bloqueoCritico(faena.resumen)
            ?: com.duoc.aquaflow.domain.ReglasCierre.errorCampos(
                cierre.duracionMinutos, cierre.observaciones, cierre.revisionSalida
            )
            ?: com.duoc.aquaflow.domain.ReglasCierre.errorMediciones(cierre.mediciones)
        require(error == null) { error.orEmpty() }
        require(com.duoc.aquaflow.domain.ReglasSecciones.encuesta(cierre.saludSalida) == com.duoc.aquaflow.model.EstadoSeccion.COMPLETA) {
            "Completa la encuesta de salud de salida."
        }
        val registro = cierre.copy(observaciones = cierre.observaciones.trim(), cerradoPor = usuario.nombre, cerradoEn = ahora)
        guardar(fila.copy(cierreJson = FaenaCodec.cierreATexto(registro), actualizadoEn = ahora))
    }

    @Query("UPDATE aperturas SET intentosBloqueadosJson = :json WHERE id = :id")
    suspend fun actualizarIntentos(id: String, json: String)

    @Transaction
    suspend fun registrarBloqueo(apertura: AperturaEntity, intento: IntentoBloqueado) {
        val previa = buscar(apertura.id)
        if (previa == null) guardar(apertura)
        else require(previa.supervisorACargo == apertura.supervisorACargo)
        anexarIntento(previa ?: apertura, intento)
    }

    private suspend fun anexarIntento(fila: AperturaEntity, intento: IntentoBloqueado) {
        val intentos = FaenaCodec.intentosBloqueadosDesde(fila.intentosBloqueadosJson) + intento
        actualizarIntentos(fila.id, FaenaCodec.intentosBloqueadosATexto(intentos))
    }

    @Transaction
    suspend fun guardarDecisionValidada(id: String, decision: RegistroDecision, soloAuditar: Boolean = false): String? {
        val fila = checkNotNull(buscar(id)) { "La faena no existe." }
        check(fila.decisionJson == null) { "La faena ya tiene una decisión." }
        val resumen = fila.aFaena().resumen
        val evaluacion = ReglasDecision.evaluar(resumen)
        if (soloAuditar && (decision.decision != Decision.AUTORIZADA || evaluacion.resultado != ResultadoFaena.REQUIERE_REVISION)) {
            error("La faena ya no presenta un bloqueo crítico.")
        }
        val error = ReglasDecision.errorDecision(decision.decision, evaluacion.resultado, decision.motivo)
            ?: "Completa las secciones antes de decidir.".takeIf { ReglasDecision.faltantes(resumen).isNotEmpty() }
        if (error != null) {
            anexarIntento(
                fila,
                IntentoBloqueado(
                    responsable = decision.decididoPor.ifBlank { "usuario no identificado" },
                    fecha = System.currentTimeMillis(),
                    motivo = buildString {
                        append(error)
                        evaluacion.motivos.forEach { append(" ").append(it) }
                        decision.motivo.trim().takeIf { it.isNotEmpty() }?.let {
                            append(". Justificación ingresada: ")
                            append(it)
                        }
                    },
                    accion = decision.decision.name
                )
            )
            return error
        }
        check(guardarDecision(id, FaenaCodec.decisionATexto(decision.copy(motivo = decision.motivo.trim())), System.currentTimeMillis()) == 1) {
            "La faena no existe o ya tiene una decisión."
        }
        return null
    }

    // Una decisión ya tomada no se sobrescribe (queda como respaldo de auditoría).
    // Devuelve las filas cambiadas: 0 si la faena no existe o ya estaba decidida.
    @Query("UPDATE aperturas SET decisionJson = :json, actualizadoEn = :ahora WHERE id = :id AND decisionJson IS NULL")
    suspend fun guardarDecision(id: String, json: String, ahora: Long): Int
    @Query("UPDATE aperturas SET cierreJson = :json, actualizadoEn = :ahora WHERE id = :id AND cierreJson IS NULL AND decisionJson = :decisionEsperada")
    suspend fun guardarCierre(id: String, json: String, ahora: Long, decisionEsperada: String): Int
}
