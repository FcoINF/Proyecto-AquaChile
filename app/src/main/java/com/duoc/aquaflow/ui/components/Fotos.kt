package com.duoc.aquaflow.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun SeccionFotos(cantidadFotos: Int, totalFotos: Int) {
    AquaSectionCard(title = "Evidencias fotográficas") {
        Text(
            "$cantidadFotos de $totalFotos fotos obligatorias",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
