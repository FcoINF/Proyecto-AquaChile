package com.duoc.aquaflow.data.local

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey
import com.duoc.aquaflow.model.FaenaGuardada
import com.duoc.aquaflow.model.FichaBuzo
import com.duoc.aquaflow.model.PreChequeo
import com.duoc.aquaflow.model.ResumenFaena
import com.duoc.aquaflow.model.CondicionesMaritimas
import com.duoc.aquaflow.model.CategoriaBuzo
import com.google.gson.Gson

private val gsonApertura = Gson()

// Una fila por faena: la apertura en columnas y cada sección (checklist, AST, salud, decisión)
// como texto JSON. Una sección en null significa que todavía no se registra.
@Entity(tableName = "aperturas")
data class AperturaEntity(
    @PrimaryKey val id: String,
    val centroCultivo: String,
    val fecha: String,
    val hora: String,
    val buzoAsignado: String,
    val supervisorACargo: String,
    val condicionesListas: Boolean = false,
    val embarcacionLista: Boolean? = null,
    val comunicacionesOperativas: Boolean? = null,
    val centroId: String = "",
    val buzoId: String = "",
    val edadBuzo: Int = 0,
    val imcBuzo: Double = 0.0,
    val examenPreocupacionalVigente: Boolean? = null,
    val vigenciaExamenPreocupacional: String = "",
    val puntajeCalbuco: Int? = null,
    val testEsfuerzoVigente: Boolean? = null,
    val vigenciaTestEsfuerzo: String = "",
    val buzoEmergenciaDisponible: Boolean? = null,
    val actualizadoEn: Long,
    val checklistJson: String? = null,
    val astJson: String? = null,
    val encuestaJson: String? = null,
    val decisionJson: String? = null,
    val cierreJson: String? = null,
    val tareasJson: String? = null,
    val inicioJson: String? = null,
    val intentosBloqueadosJson: String = "[]",
    val meteorologiaJson: String? = null,
    val planInmersionJson: String? = null, // Conserva los datos de instalaciones que ya usaron el formulario.
    val buzoEmergenciaJson: String? = null,
    @ColumnInfo(defaultValue = "'BASICO_MARISCADOR'")
    val categoria: String = CategoriaBuzo.BASICO_MARISCADOR.name
) {
    fun aModelo() = PreChequeo(
        id, centroCultivo, fecha, hora, buzoAsignado, supervisorACargo,
        condicionesListas, embarcacionLista, comunicacionesOperativas,
        centroId, buzoId, edadBuzo, imcBuzo, examenPreocupacionalVigente,
        vigenciaExamenPreocupacional, puntajeCalbuco, testEsfuerzoVigente,
        vigenciaTestEsfuerzo, buzoEmergenciaDisponible,
        meteorologiaJson?.let { gsonApertura.fromJson(it, CondicionesMaritimas::class.java) },
        buzoEmergenciaJson?.let { gsonApertura.fromJson(it, FichaBuzo::class.java) },
        CategoriaBuzo.valueOf(categoria)
    )

    fun aFaena() = FaenaGuardada(
        resumen = ResumenFaena(
            apertura = aModelo(),
            checklist = checklistJson?.let(FaenaCodec::checklistDesde),
            ast = astJson?.let(FaenaCodec::astDesde),
            encuesta = encuestaJson?.let(FaenaCodec::encuestaDesde),
            tareas = tareasJson?.let(FaenaCodec::tareasDesde)
        ),
        decision = decisionJson?.let(FaenaCodec::decisionDesde),
        cierre = cierreJson?.let(FaenaCodec::cierreDesde),
        inicio = inicioJson?.let(FaenaCodec::inicioDesde),
        intentosBloqueados = FaenaCodec.intentosBloqueadosDesde(intentosBloqueadosJson)
    )

    companion object {
        fun desde(apertura: PreChequeo, actualizadoEn: Long) = AperturaEntity(
            apertura.id, apertura.centroCultivo, apertura.fecha, apertura.hora,
            apertura.buzoAsignado, apertura.supervisorACargo,
            apertura.condicionesListas, apertura.embarcacionLista, apertura.comunicacionesOperativas,
            apertura.centroId, apertura.buzoId, apertura.edadBuzo, apertura.imcBuzo,
            apertura.examenPreocupacionalVigente, apertura.vigenciaExamenPreocupacional,
            apertura.puntajeCalbuco, apertura.testEsfuerzoVigente, apertura.vigenciaTestEsfuerzo,
            apertura.buzoEmergenciaDisponible, actualizadoEn,
            meteorologiaJson = apertura.meteorologia?.let(gsonApertura::toJson),
            buzoEmergenciaJson = apertura.buzoEmergencia?.let(gsonApertura::toJson),
            categoria = apertura.categoria.name
        )
    }
}

internal fun AperturaEntity.mismosDatosQue(otra: AperturaEntity) =
    centroCultivo == otra.centroCultivo && fecha == otra.fecha && hora == otra.hora &&
        buzoAsignado == otra.buzoAsignado && supervisorACargo == otra.supervisorACargo &&
        condicionesListas == otra.condicionesListas && embarcacionLista == otra.embarcacionLista &&
        comunicacionesOperativas == otra.comunicacionesOperativas && centroId == otra.centroId &&
        buzoId == otra.buzoId && edadBuzo == otra.edadBuzo && imcBuzo == otra.imcBuzo &&
        examenPreocupacionalVigente == otra.examenPreocupacionalVigente &&
        vigenciaExamenPreocupacional == otra.vigenciaExamenPreocupacional &&
        puntajeCalbuco == otra.puntajeCalbuco && testEsfuerzoVigente == otra.testEsfuerzoVigente &&
        vigenciaTestEsfuerzo == otra.vigenciaTestEsfuerzo &&
        buzoEmergenciaDisponible == otra.buzoEmergenciaDisponible &&
        buzoEmergenciaJson == otra.buzoEmergenciaJson && categoria == otra.categoria
