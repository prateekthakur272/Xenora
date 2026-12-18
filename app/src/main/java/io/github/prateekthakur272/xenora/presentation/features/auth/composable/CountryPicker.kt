package io.github.prateekthakur272.xenora.presentation.features.auth.composable

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.prateekthakur272.xenora.domain.model.Country
import io.github.prateekthakur272.xenora.presentation.common.AppIcons
import io.github.prateekthakur272.xenora.presentation.common.EmptyState
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.features.auth.viewmodel.CountryViewModel
import java.text.Normalizer

/** One line of the picker list: a section header or a selectable country. */
private sealed interface Row {
    val key: String
    data class Header(val title: String) : Row { override val key = "h_$title" }
    data class Item(val country: Country, val section: String) : Row { override val key = "${section}_${country.iso}" }
}

private fun firstLetter(name: String): String {
    val c = Normalizer.normalize(name, Normalizer.Form.NFD).firstOrNull { it.isLetter() } ?: return "#"
    return c.uppercaseChar().toString()
}

private fun buildRows(viewModel: CountryViewModel, query: String, suggested: Country?): List<Row> {
    if (query.isNotBlank()) return viewModel.search(query).map { Row.Item(it, "r") }
    return buildList {
        if (suggested != null) {
            add(Row.Header("Suggested"))
            add(Row.Item(suggested, "s"))
        }
        viewModel.all.groupBy { firstLetter(it.name) }.toSortedMap().forEach { (letter, list) ->
            add(Row.Header(letter))
            list.forEach { add(Row.Item(it, "a")) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CountryPicker(
    viewModel: CountryViewModel,
    selectedIso: String?,
    suggested: Country?,
    onPick: (Country) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val rows = remember(query, suggested) { buildRows(viewModel, query, suggested) }
    // Open scrolled so the current country is visible.
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = remember {
            (buildRows(viewModel, "", suggested).indexOfFirst { it is Row.Item && it.section == "a" && it.country.iso == selectedIso } - 2).coerceAtLeast(0)
        },
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = 560.dp,
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 320.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Choose a country", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(AppIcons.Close, contentDescription = "Close") }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search country or code") },
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(AppIcons.Close, contentDescription = "Clear search") }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            )
            if (rows.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                    EmptyState(Illustration.NoResults, "No country found", subtitle = "Nothing matches \"${query.trim()}\".")
                }
            } else {
                LazyColumn(state = listState, modifier = Modifier.weight(1f, fill = false), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
                    rows.forEach { row ->
                        when (row) {
                            is Row.Header -> stickyHeader(key = row.key) { SectionHeader(row.title) }
                            is Row.Item -> item(key = row.key) { CountryRow(row.country, row.country.iso == selectedIso) { onPick(row.country) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 28.dp, vertical = 6.dp),
    )
}

@Composable
private fun CountryRow(country: Country, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 1.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(country.flag, fontSize = 24.sp)
        Spacer(Modifier.width(16.dp))
        Text(
            country.name,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Text(
                "+${country.dialCode}",
                Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Icon(AppIcons.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
    }
}
