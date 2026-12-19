package com.reelhome.app.search

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.reelhome.app.designsystem.theme.*
import com.reelhome.app.designsystem.components.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.reelhome.app.core.model.CatalogFilters
import com.reelhome.app.core.model.Countries
import com.reelhome.app.core.model.Genres
import com.reelhome.app.core.model.Languages
import com.reelhome.app.core.model.MediaType
import com.reelhome.app.core.model.Provider
import com.reelhome.app.core.model.SortOrder
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineCard
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary

/** A labelled single-select chip row. Tapping the selected chip clears it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChipRow(
    label: String,
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T?) -> Unit
) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = CineTextSecondary,
            modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 4.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(options, key = { it.second }) { (value, text) ->
                FilterChip(
                    shape = CircleShape,
                    selected = value == selected,
                    onClick = { onSelect(if (value == selected) null else value) },
                    label = { Text(text) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CineCard,
                        labelColor = CineTextPrimary,
                        selectedContainerColor = CineAccent,
                        selectedLabelColor = CineBackground
                    ),
                    border = null
                )
            }
        }
    }
}

private val currentYear = java.time.Year.now().value

/** All filters from the spec: type, genre, language, country, year, platform, rating, runtime, sort. */
@Composable
fun FilterPanel(
    filters: CatalogFilters,
    providers: List<Provider>,
    onChange: (CatalogFilters) -> Unit,
    showType: Boolean = true
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().animateContentSize()) {
        if (showType) {
            ChipRow("Type", listOf(MediaType.MOVIE to "Movies", MediaType.TV to "Series"), filters.type) {
                onChange(filters.copy(type = it))
            }
        }
        ChipRow("Genre", Genres.all.map { it.movieId to it.name }, filters.genreId) {
            onChange(filters.copy(genreId = it))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { expanded = !expanded }) {
                Icon(Icons.Rounded.Tune, null, Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Text(if (expanded) "Fewer filters" else "All filters")
                Icon(if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null)
            }
            Spacer(Modifier.weight(1f))
            if (filters != CatalogFilters()) TextButton(onClick = { onChange(CatalogFilters()) }) { Text("Reset") }
        }
        if (!expanded) {
            if (!filters.copy(genreId = null).isEmpty || filters.sort != SortOrder.POPULARITY) {
                ActiveFilterSummary(filters, providers)
            }
            return@Column
        }
        ChipRow("Language", Languages.all.filter { it.code != "other" }.map { it.code to it.english }, filters.language) {
            onChange(filters.copy(language = it))
        }
        ChipRow("Country", Countries.all.filter { it.code != "OTHER" }.map { it.code to "${it.flag} ${it.name}" }, filters.country) {
            onChange(filters.copy(country = it))
        }
        val decades = listOf(
            (currentYear - 1) to "Last 2 years", 2010 to "2010s", 2000 to "2000s", 1990 to "1990s", 1980 to "1980s", 1900 to "Before 1980"
        )
        ChipRow("Year", decades, filters.yearFrom) { from ->
            val to = when (from) {
                null -> null
                currentYear - 1 -> null
                1900 -> 1979
                else -> from + 9
            }
            onChange(filters.copy(yearFrom = from, yearTo = to))
        }
        if (providers.isNotEmpty()) {
            ChipRow("Streaming platform", providers.map { it.id to it.name }, filters.providerId) {
                onChange(filters.copy(providerId = it))
            }
        }
        ChipRow("Rating", listOf(8.0 to "8+", 7.0 to "7+", 6.0 to "6+"), filters.minRating) {
            onChange(filters.copy(minRating = it))
        }
        ChipRow("Runtime", listOf(90 to "Under 90 min", 120 to "Under 2 h", 150 to "Under 2.5 h"), filters.maxRuntime) {
            onChange(filters.copy(maxRuntime = it))
        }
        ChipRow("Sort", SortOrder.entries.map { it to it.label }, filters.sort) {
            onChange(filters.copy(sort = it ?: SortOrder.POPULARITY))
        }
        Spacer(Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveFilterSummary(filters: CatalogFilters, providers: List<Provider> = emptyList()) {
    val parts = listOfNotNull(
        providers.firstOrNull { it.id == filters.providerId }?.name,
        filters.sort.takeIf { it != SortOrder.POPULARITY }?.label,
        filters.genreId?.let { Genres.name(it) },
        filters.language?.let { Languages.name(it) },
        filters.country?.let { Countries.name(it) },
        filters.yearFrom?.let { "From $it" },
        filters.minRating?.let { "$it+" },
        filters.maxRuntime?.let { "< $it min" }
    )
    if (parts.isEmpty()) return
    FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        parts.forEach { Text(it, style = MaterialTheme.typography.labelMedium, color = CineAccent) }
    }
}
