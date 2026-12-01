package com.duoc.aquaflow.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun AquaSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    collapsible: Boolean = false,
    centered: Boolean = false,
    onEdit: (() -> Unit)? = null,
    initiallyExpanded: Boolean = !collapsible,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable(title, collapsible) { mutableStateOf(initiallyExpanded) }
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = alignment
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val header = if (collapsible) {
                    Modifier.weight(1f).heightIn(min = 48.dp).toggleable(
                        value = expanded,
                        role = Role.Button,
                        onValueChange = { expanded = it }
                    )
                } else Modifier.weight(1f)
                Row(
                    modifier = header,
                    horizontalArrangement = Arrangement.spacedBy(12.dp, alignment),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    icon?.let {
                        Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(
                        modifier = Modifier.weight(1f, fill = !centered),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = alignment
                    ) {
                        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = textAlign)
                        if (subtitle != null) {
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = textAlign
                            )
                        }
                    }
                }
                onEdit?.let { editar ->
                    IconButton(onClick = editar) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar $title", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                if (collapsible) {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "Contraer $title" else "Expandir $title",
                            modifier = Modifier.rotate(if (expanded) 180f else 0f)
                        )
                    }
                }
            }
            if (expanded) content()
        }
    }
}
