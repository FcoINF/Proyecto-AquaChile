package com.duoc.aquaflow.backend;

public enum CategoriaBuzo {
    BASICO_MARISCADOR("Básico / Mariscador", 1, 90),
    INTERMEDIO("Intermedio", 2, 150),
    AVANZADO("Avanzado", 3, 240);

    private final String etiqueta;
    private final int maxInmersionesDiarias;
    private final int maxMinutosDiarios;

    CategoriaBuzo(String etiqueta, int maxInmersionesDiarias, int maxMinutosDiarios) {
        this.etiqueta = etiqueta;
        this.maxInmersionesDiarias = maxInmersionesDiarias;
        this.maxMinutosDiarios = maxMinutosDiarios;
    }

    String etiqueta() {
        return etiqueta;
    }

    int maxInmersionesDiarias() {
        return maxInmersionesDiarias;
    }

    int maxMinutosDiarios() {
        return maxMinutosDiarios;
    }
}
