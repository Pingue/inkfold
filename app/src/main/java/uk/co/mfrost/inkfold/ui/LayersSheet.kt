package uk.co.mfrost.inkfold.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uk.co.mfrost.inkfold.model.Layer

/**
 * Lists a document's layers top-first (the conventional layer-panel order,
 * the reverse of how [layers] is stored), letting the user pick the active
 * layer, toggle visibility, reorder, rename, add and remove layers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayersSheet(
    layers: List<Layer>,
    activeLayerId: String,
    onSelect: (String) -> Unit,
    onToggleVisible: (Layer) -> Unit,
    onMove: (id: String, delta: Int) -> Unit,
    onAdd: (String) -> Unit,
    onRename: (id: String, name: String) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Layer?>(null) }
    var removing by remember { mutableStateOf<Layer?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Layers", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { adding = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text("Add layer")
                }
            }
            Column(
                Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()).padding(horizontal = 8.dp),
            ) {
                val lastIndex = layers.lastIndex
                for ((index, layer) in layers.withIndex().reversed()) {
                    LayerRow(
                        layer = layer,
                        active = layer.id == activeLayerId,
                        canMoveUp = index < lastIndex,
                        canMoveDown = index > 0,
                        canRemove = layers.size > 1,
                        onSelect = { onSelect(layer.id) },
                        onToggleVisible = { onToggleVisible(layer) },
                        onMoveUp = { onMove(layer.id, 1) },
                        onMoveDown = { onMove(layer.id, -1) },
                        onRename = { renaming = layer },
                        onRemove = { removing = layer },
                    )
                }
            }
        }
    }

    if (adding) {
        TextPromptDialog(
            title = "New layer",
            initial = "Layer ${layers.size + 1}",
            confirmLabel = "Add",
            onConfirm = { adding = false; onAdd(it.ifBlank { "Layer ${layers.size + 1}" }) },
            onDismiss = { adding = false },
        )
    }

    renaming?.let { layer ->
        TextPromptDialog(
            title = "Rename layer",
            initial = layer.name,
            confirmLabel = "Rename",
            onConfirm = { renaming = null; if (it.isNotBlank()) onRename(layer.id, it) },
            onDismiss = { renaming = null },
        )
    }

    removing?.let { layer ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Delete layer?") },
            text = { Text("Delete '${layer.name}' and everything drawn on it, on every page?") },
            confirmButton = {
                TextButton(onClick = { removing = null; onRemove(layer.id) }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun LayerRow(
    layer: Layer,
    active: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    onSelect: () -> Unit,
    onToggleVisible: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRename: () -> Unit,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = active, onClick = onSelect)
        Text(
            layer.name,
            style = MaterialTheme.typography.bodyLarge,
            color = if (layer.visible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onToggleVisible) {
            Icon(
                if (layer.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                contentDescription = if (layer.visible) "Hide ${layer.name}" else "Show ${layer.name}",
            )
        }
        IconButton(onClick = onMoveUp, enabled = canMoveUp) {
            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move ${layer.name} up")
        }
        IconButton(onClick = onMoveDown, enabled = canMoveDown) {
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move ${layer.name} down")
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More options for ${layer.name}")
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; onRename() })
                DropdownMenuItem(
                    text = { Text("Delete") },
                    enabled = canRemove,
                    onClick = { menu = false; onRemove() },
                )
            }
        }
    }
}
