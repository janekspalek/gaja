package com.gaja.app.ui.search

import androidx.compose.foundation.background
import com.gaja.app.ui.theme.GajaIcons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.gaja.app.domain.Place
import com.gaja.app.domain.TransitException
import com.gaja.app.ui.components.BackButton
import com.gaja.app.ui.components.ClickableRow
import com.gaja.app.ui.components.EmptyState
import com.gaja.app.ui.components.ErrorState
import com.gaja.app.ui.components.FilterPill
import com.gaja.app.ui.components.MetaText
import com.gaja.app.ui.theme.Accent
import com.gaja.app.ui.theme.AccentDim
import com.gaja.app.ui.theme.Background
import com.gaja.app.ui.theme.Card
import com.gaja.app.ui.theme.Stroke
import com.gaja.app.ui.theme.TextPrimary
import com.gaja.app.ui.theme.TextTertiary
import kotlinx.coroutines.delay

/** What the picked place is for: a trip end, or a saved slot / favourite. */
enum class SearchField(val hint: String) {
    FROM("Starting point"), TO("Where to?"), HOME("Search for your home"), WORK("Search for your work"), SAVE("Add a place")
}

private val suggestions = listOf("코엑스", "경복궁", "명동", "잠실", "홍대", "서울역")

@Composable
fun SearchScreen(
    field: SearchField,
    recents: List<Place>,
    search: suspend (String) -> Result<List<Place>>,
    onPick: (Place) -> Unit,
    onCurrentLocation: () -> Unit,
    onBack: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<TransitException?>(null) }
    var attempt by remember { mutableStateOf(0) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(query, attempt) {
        if (query.isBlank()) { results = null; error = null; return@LaunchedEffect }
        delay(300) // debounce: the real API counts every call against the quota
        loading = true
        search(query)
            .onSuccess { results = it; error = null }
            .onFailure { e -> error = e as? TransitException; results = if (e is TransitException) null else emptyList() }
        loading = false
    }

    Column(Modifier.fillMaxSize().background(Background).statusBarsPadding().imePadding()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Spacer(Modifier.width(12.dp))
            TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f).focusRequester(focus),
                placeholder = { Text(field.hint) },
                leadingIcon = { Icon(GajaIcons.Search, null, tint = TextTertiary) },
                trailingIcon = {
                    if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Accent)
                    else if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(GajaIcons.Close, "Clear", tint = TextTertiary) }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { results?.firstOrNull()?.let(onPick) }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Card, unfocusedContainerColor = Card,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = Accent, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                ),
            )
        }

        LazyColumn(Modifier.fillMaxSize()) {
            if (field == SearchField.FROM && query.isBlank()) {
                item {
                    ClickableRow(onCurrentLocation) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(AccentDim), contentAlignment = Alignment.Center) {
                            Icon(GajaIcons.MyLocation, null, tint = Accent)
                        }
                        Spacer(Modifier.width(16.dp))
                        Text("Use current location", style = MaterialTheme.typography.titleMedium, color = Accent)
                    }
                }
            }
            val shown = results
            when {
                error != null -> item {
                    ErrorState(error!!.error, onRetry = { attempt++ }, modifier = Modifier.fillMaxWidth())
                }
                query.isBlank() -> {
                    item {
                        Text("Try", color = TextTertiary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            suggestions.take(4).forEach { s -> FilterPill(s, false, { query = s }) }
                        }
                    }
                    if (recents.isNotEmpty()) {
                        item { Text("Recent", color = TextTertiary, modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 4.dp)) }
                        items(recents, key = { "r" + it.id }) { p -> PlaceRow(p, Icons.Rounded.History) { onPick(p) } }
                    }
                }
                shown != null && shown.isEmpty() && !loading -> item {
                    EmptyState(Icons.Rounded.SearchOff, "No places found", "Try the Korean name, a station, or a landmark.", Modifier.fillMaxWidth())
                }
                shown != null -> items(shown, key = { it.id }) { p -> PlaceRow(p, GajaIcons.Place) { onPick(p) } }
            }
        }
    }
}

@Composable
private fun PlaceRow(place: Place, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    ClickableRow(onClick) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Card), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = TextTertiary)
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(place.name, style = MaterialTheme.typography.titleMedium)
            val sub = listOfNotNull(place.local, place.address.takeIf { it.isNotBlank() }).joinToString(" · ")
            if (sub.isNotEmpty()) MetaText(sub, color = TextTertiary)
        }
    }
    HorizontalDivider(color = Stroke, modifier = Modifier.padding(start = 76.dp, end = 20.dp))
}
