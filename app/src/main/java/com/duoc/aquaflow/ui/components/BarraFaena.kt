package com.duoc.aquaflow.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraFaena(
    titulo: String,
    onVolver: (() -> Unit)? = null,
    subtitulo: String? = null,
    habilitada: Boolean = true,
    acciones: @Composable RowScope.() -> Unit = {}
) {
    val colores = MaterialTheme.colorScheme
    Column {
        TopAppBar(
            title = {
                Column {
                    Text(titulo, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (subtitulo != null) {
                        Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            },
            navigationIcon = {
                if (onVolver != null) {
                    IconButton(
                        onClick = onVolver,
                        enabled = habilitada,
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp).size(48.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = colores.primaryContainer,
                            contentColor = colores.primary
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            },
            actions = acciones,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = colores.surface,
                titleContentColor = colores.onSurface,
                actionIconContentColor = colores.primary
            )
        )
        HorizontalDivider(color = colores.outlineVariant)
    }
}
