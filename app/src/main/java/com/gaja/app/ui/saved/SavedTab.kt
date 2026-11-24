package com.gaja.app.ui.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gaja.app.R
import com.gaja.app.domain.Place
import com.gaja.app.domain.SavedKind
import com.gaja.app.domain.SavedPlace
import com.gaja.app.ui.components.ClickableRow
import com.gaja.app.ui.components.MetaText
import com.gaja.app.ui.components.SecondaryButton
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.AccentDim
import com.gaja.app.ui.theme.Card
import com.gaja.app.ui.theme.Sheet
import com.gaja.app.ui.theme.Stroke
import com.gaja.app.ui.theme.TextPrimary
import com.gaja.app.ui.theme.TextSecondary
import com.gaja.app.ui.theme.TextTertiary

@Composable
fun SavedTab(
    saved: List<SavedPlace>,
    popular: List<Place>,
    onOpen: (SavedPlace) -> Unit,
    onSetSlot: (SavedKind) -> Unit,
    onAdd: () -> Unit,
    onRename: (SavedPlace, String) -> Unit,
    onRemove: (SavedPlace) -> Unit,
    onPopular: (Place) -> Unit,
) {
    val home = saved.firstOrNull { it.kind == SavedKind.HOME }
    val work = saved.firstOrNull { it.kind == SavedKind.WORK }
    val list = saved.filter { it.kind == SavedKind.FAVORITE || it.kind == SavedKind.STATION }
    var renaming by remember { mutableStateOf<SavedPlace?>(null) }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Text("Saved", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(20.dp)) }
        item {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SlotCard(Modifier.weight(1f), R.drawable.ic_home, "Home", home, { home?.let(onOpen) ?: onSetSlot(SavedKind.HOME) }) { onSetSlot(SavedKind.HOME) }
                SlotCard(Modifier.weight(1f), R.drawable.ic_work, "Work", work, { work?.let(onOpen) ?: onSetSlot(SavedKind.WORK) }) { onSetSlot(SavedKind.WORK) }
            }
        }
        item {
            Row(Modifier.padding(start = 20.dp, end = 12.dp, top = 24.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Places and stations", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onAdd) {
                    Icon(vector(R.drawable.ic_add), null, tint = Accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add place", color = Accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (list.isEmpty()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    MetaText("Nothing saved yet. Save a station with its bookmark button, or add any place.", color = TextTertiary)
                    Spacer(Modifier.height(12.dp))
                    SecondaryButton("Add a place", onAdd, Modifier.fillMaxWidth())
                }
            }
        } else {
            items(list, key = { it.id }) { s ->
                SavedRow(s, onClick = { onOpen(s) }, onRename = { renaming = s }, onRemove = { onRemove(s) })
                HorizontalDivider(color = Stroke, modifier = Modifier.padding(horizontal = 20.dp))
            }
        }
        item {
            Text("Popular in Seoul", style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 4.dp))
        }
        items(popular, key = { "pop_" + it.id }) { p ->
            ClickableRow({ onPopular(p) }) {
                Icon(vector(R.drawable.ic_place), null, tint = TextTertiary)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = MaterialTheme.typography.titleMedium)
                    MetaText(p.address, color = TextTertiary)
                }
            }
        }
    }

    renaming?.let { s -> RenameDialog(s, onDismiss = { renaming = null }) { onRename(s, it); renaming = null } }
}

@Composable
private fun vector(id: Int): ImageVector = ImageVector.vectorResource(id)

@Composable
private fun SlotCard(modifier: Modifier, icon: Int, title: String, slot: SavedPlace?, onClick: () -> Unit, onEdit: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(24.dp)).background(Card).border(1.dp, Stroke, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (slot != null) AccentDim else Sheet),
                contentAlignment = Alignment.Center) {
                Icon(vector(icon), null, tint = if (slot != null) Accent else TextTertiary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.weight(1f))
            if (slot != null) Text("Change", color = TextTertiary, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onEdit).padding(6.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(slot?.place?.name ?: "Set $title".lowercase().replaceFirstChar { it.uppercase() },
            color = if (slot != null) TextSecondary else Accent, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SavedRow(s: SavedPlace, onClick: () -> Unit, onRename: () -> Unit, onRemove: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    ClickableRow(onClick) {
        Icon(vector(if (s.kind == SavedKind.STATION) R.drawable.ic_train else R.drawable.ic_star), null, tint = Accent)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(s.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = if (s.label != s.place.name) s.place.name else s.place.address
            if (sub.isNotBlank()) MetaText(sub, color = TextTertiary)
        }
        Box {
            IconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, "More", tint = TextTertiary) }
            DropdownMenu(menu, { menu = false }, containerColor = Card) {
                DropdownMenuItem({ Text("Rename", color = TextPrimary) }, { menu = false; onRename() })
                DropdownMenuItem({ Text("Remove", color = TextPrimary) }, { menu = false; onRemove() })
            }
        }
    }
}

@Composable
private fun RenameDialog(s: SavedPlace, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(s.label) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Sheet,
        title = { Text("Rename") },
        text = {
            OutlinedTextField(
                text, { text = it }, singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Accent, cursorColor = Accent,
                    focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
            )
        },
        confirmButton = { TextButton({ onSave(text) }, enabled = text.isNotBlank()) { Text("Save", color = Accent) } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = TextSecondary) } },
    )
}
