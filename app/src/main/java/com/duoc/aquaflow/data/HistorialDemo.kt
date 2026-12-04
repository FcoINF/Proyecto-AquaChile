package com.duoc.aquaflow.data

import com.duoc.aquaflow.model.EncuestaSalud
import com.duoc.aquaflow.model.EstadoFaena
import com.duoc.aquaflow.model.HistorialItem
import com.duoc.aquaflow.model.FaenaGuardada
import com.duoc.aquaflow.model.MedicionesInmersion
import com.duoc.aquaflow.model.NivelSalud
import com.duoc.aquaflow.model.OrigenMedicion
import com.duoc.aquaflow.model.PreChequeo
import com.duoc.aquaflow.model.RegistroCierre
import com.duoc.aquaflow.model.ResumenFaena

/**
 * Datos de referencia conservados del prototipo.
 * El historial de la aplicación consulta Room y no utiliza esta lista.
 */
object HistorialDemo {
    val faenaInicio = FaenaGuardada(
        resumen = ResumenFaena(
            apertura = PreChequeo(
                id = "DEMO-001",
                centroCultivo = "Centro Demo Nébula",
                fecha = "02/12/2026",
                hora = "09:10",
                buzoAsignado = "Buzo Demo Alfa",
                supervisorACargo = "Supervisor Demo"
            ),
            checklist = null,
            ast = null,
            encuesta = null
        ),
        cierre = RegistroCierre(
            duracionMinutos = 36,
            observaciones = "Inspección visual de la red en la jaula 04. Revisión de salida registrada.",
            revisionSalida = true,
            cerradoPor = "Supervisor Demo",
            mediciones = MedicionesInmersion(
                tiempoFondoMinutos = 32,
                profundidadMaximaMetros = 12.5,
                descensoMaximo = 8.0,
                ascensoMaximo = 6.0,
                origen = OrigenMedicion.MANUAL
            )
        )
    )

    val faenas = listOf(
        HistorialItem(
            id = "1",
            codigo = "F-2026-001",
            centroCultivo = "Centro Demo Nébula",
            buzoAsignado = "Buzo Demo Alfa",
            supervisorACargo = "supervisor",
            fecha = "2026-10-15",
            hora = "08:30",
            estado = EstadoFaena.CERRADA,
            encuesta = EncuestaSalud(120, 80, 98, emptyList(), NivelSalud.NORMAL)
        ),
        HistorialItem(
            id = "2",
            codigo = "F-2026-002",
            centroCultivo = "Centro Demo Fiordo Esmeralda",
            buzoAsignado = "Buzo Demo Bravo",
            supervisorACargo = "supervisor",
            fecha = "2026-10-14",
            hora = "09:15",
            estado = EstadoFaena.AUTORIZADA,
            encuesta = EncuestaSalud(138, 88, 96, emptyList(), NivelSalud.ATENCION)
        ),
        HistorialItem(
            id = "3",
            codigo = "F-2026-003",
            centroCultivo = "Centro Demo Bahía Horizonte",
            buzoAsignado = "Buzo Demo Charlie",
            supervisorACargo = "jefe",
            fecha = "2026-10-12",
            hora = "07:45",
            estado = EstadoFaena.RECHAZADA,
            encuesta = EncuestaSalud(165, 102, 90, listOf("¿Consumió alcohol en las últimas 24 horas?"), NivelSalud.CRITICO)
        ),
        HistorialItem(
            id = "4",
            codigo = "F-2026-004",
            centroCultivo = "Centro Demo Nébula",
            buzoAsignado = "Buzo Demo Delta",
            supervisorACargo = "supervisor",
            fecha = "2026-10-10",
            hora = "10:00",
            estado = EstadoFaena.PRECHEQUEO,
            encuesta = null
        ),
        HistorialItem(
            id = "5",
            codigo = "F-2026-005",
            centroCultivo = "Centro Demo Estero Boreal",
            buzoAsignado = "Buzo Demo Eco",
            supervisorACargo = "jefe",
            fecha = "2026-10-08",
            hora = "08:00",
            estado = EstadoFaena.CERRADA,
            encuesta = EncuestaSalud(118, 78, 99, emptyList(), NivelSalud.NORMAL)
        ),
        HistorialItem(
            id = "6",
            codigo = "F-2026-006",
            centroCultivo = "Centro Demo Fiordo Esmeralda",
            buzoAsignado = "Buzo Demo Alfa",
            supervisorACargo = "supervisor",
            fecha = "2026-10-05",
            hora = "09:30",
            estado = EstadoFaena.AUTORIZADA,
            encuesta = EncuestaSalud(122, 79, 97, emptyList(), NivelSalud.NORMAL)
        ),
        HistorialItem(
            id = "7",
            codigo = "F-2026-007",
            centroCultivo = "Centro Demo Bahía Horizonte",
            buzoAsignado = "Buzo Demo Charlie",
            supervisorACargo = "jefe",
            fecha = "2026-10-02",
            hora = "07:30",
            estado = EstadoFaena.RECHAZADA,
            encuesta = null
        )
    )
}
