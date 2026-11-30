package com.duoc.aquaflow.domain

import com.duoc.aquaflow.model.FamiliaTablas

internal data class FilaSinParadas(val profundidadMetros: Double, val limiteMinutos: Int?)

internal object ReferenciaDescompresion {
    const val PROFUNDIDAD_MAXIMA_CON_AIRE_METROS = 57

    // DIRECTEMAR, Ord. 8.330/1 de 16-08-2021, Tabla I americana (hoja 7) y Tabla III española (hoja 49).
    // null indica una celda sin límite numérico publicado, no un valor para comparar.
    private val americana = listOf(
        FilaSinParadas(3.0, null), FilaSinParadas(4.5, null), FilaSinParadas(6.0, null),
        FilaSinParadas(7.5, 1102), FilaSinParadas(9.0, 371), FilaSinParadas(10.5, 232),
        FilaSinParadas(12.0, 163), FilaSinParadas(13.5, 125), FilaSinParadas(15.0, 92),
        FilaSinParadas(16.5, 74), FilaSinParadas(18.0, 63), FilaSinParadas(21.0, 48),
        FilaSinParadas(24.0, 39), FilaSinParadas(27.0, 33), FilaSinParadas(30.0, 25),
        FilaSinParadas(33.0, 20), FilaSinParadas(36.0, 15), FilaSinParadas(39.0, 12),
        FilaSinParadas(42.0, 10), FilaSinParadas(45.0, 8), FilaSinParadas(48.0, 7),
        FilaSinParadas(51.0, 6), FilaSinParadas(54.0, 6), FilaSinParadas(57.0, 5)
    )

    private val espanola = listOf(
        FilaSinParadas(3.0, null), FilaSinParadas(4.5, null), FilaSinParadas(6.0, null),
        FilaSinParadas(7.5, null), FilaSinParadas(9.0, null), FilaSinParadas(10.5, 310),
        FilaSinParadas(12.0, 200), FilaSinParadas(15.0, 100), FilaSinParadas(18.0, 60),
        FilaSinParadas(21.0, 50), FilaSinParadas(24.0, 40), FilaSinParadas(27.0, 30),
        FilaSinParadas(30.0, 25), FilaSinParadas(33.0, 20), FilaSinParadas(36.0, 15),
        FilaSinParadas(39.0, 10), FilaSinParadas(42.0, 10), FilaSinParadas(45.0, 5),
        FilaSinParadas(48.0, 5), FilaSinParadas(51.0, 5), FilaSinParadas(54.0, 5),
        FilaSinParadas(57.0, 5)
    )

    fun fila(familia: FamiliaTablas, profundidadMetros: Double): FilaSinParadas? {
        if (!ReglasCierre.medicionPositiva(profundidadMetros)) return null
        val tabla = when (familia) {
            FamiliaTablas.AMERICANA -> americana
            FamiliaTablas.ESPANOLA -> espanola
        }
        return tabla.firstOrNull { it.profundidadMetros >= profundidadMetros }
    }
}
