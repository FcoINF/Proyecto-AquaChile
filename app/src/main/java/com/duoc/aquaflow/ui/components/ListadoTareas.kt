package com.duoc.aquaflow.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.duoc.aquaflow.model.TareaFaena

@Composable
internal fun ListadoTareas(tareas: List<TareaFaena>) {
    if (tareas.isEmpty()) Text("Sin tareas registradas")
    tareas.forEach { tarea ->
        Column {
            val marca = if (tarea.verificada) "✓" else "•"
            Text("$marca ${tarea.descripcion.ifBlank { "Tarea sin descripción" }}")
            tarea.riesgos?.takeIf { it.isNotBlank() }?.let { riesgos ->
                Text(
                    "Riesgos asociados · $riesgos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
