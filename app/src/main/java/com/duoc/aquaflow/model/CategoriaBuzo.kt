package com.duoc.aquaflow.model

enum class CategoriaBuzo(
    val etiqueta: String,
    val maxInmersionesDiarias: Int,
    val maxMinutosDiarios: Int
) {
    BASICO_MARISCADOR("Básico / Mariscador", 1, 90),
    INTERMEDIO("Intermedio", 2, 150),
    AVANZADO("Avanzado", 3, 240)
}

data class BuzoEjemplo(
    val id: String,
    val nombre: String,
    val categoria: CategoriaBuzo,
    val activo: Boolean = true
)

object BuzosEjemplo {
    val todos = listOf(
        BuzoEjemplo("BUZO-1", "Buzo Demo Alfa", CategoriaBuzo.BASICO_MARISCADOR),
        BuzoEjemplo("BUZO-2", "Buzo Demo Bravo", CategoriaBuzo.BASICO_MARISCADOR),
        BuzoEjemplo("BUZO-3", "Buzo Demo Charlie", CategoriaBuzo.INTERMEDIO),
        BuzoEjemplo("BUZO-4", "Buzo Demo Delta", CategoriaBuzo.INTERMEDIO),
        BuzoEjemplo("BUZO-5", "Buzo Demo Eco", CategoriaBuzo.AVANZADO)
    )
}
