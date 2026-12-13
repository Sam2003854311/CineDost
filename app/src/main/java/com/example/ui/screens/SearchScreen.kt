package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaTitle
import com.example.data.model.MediaType
import com.example.data.model.UiState
import com.example.ui.components.PosterCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@Composable
fun SearchScreen(
    titlesState: UiState<List<MediaTitle>>,
    searchQuery: String,
    selectedGenre: String,
    selectedLanguage: String,
    selectedMediaType: MediaType?,
    onSearchQueryChange: (String) -> Unit,
    onGenreChange: (String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onMediaTypeChange: (MediaType?) -> Unit,
    onTitleClick: (MediaTitle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allTitles = remember(titlesState) {
        (titlesState as? UiState.Success)?.data ?: emptyList()
    }
    val genres = remember(allTitles) {
        listOf("All") + allTitles.map { it.genre }.distinct().sorted()
    }
    val languages = remember(allTitles) {
        listOf("All") + allTitles.map { it.language }.distinct().sorted()
    }

    val filtered = remember(allTitles, searchQuery, selectedGenre, selectedLanguage, selectedMediaType) {
        val q = searchQuery.trim()
        allTitles.filter { item ->
            val matchesQuery = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.genre.contains(q, ignoreCase = true) ||
                item.castList.any { it.contains(q, ignoreCase = true) }
            val matchesGenre = selectedGenre == "All" || item.genre.equals(selectedGenre, ignoreCase = true)
            val matchesLang = selectedLanguage == "All" || item.language.equals(selectedLanguage, ignoreCase = true)
            val matchesType = selectedMediaType == null || item.parsedMediaType == selectedMediaType
            matchesQuery && matchesGenre && matchesLang && matchesType
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VoidNavy)
            .padding(top = 12.dp),
    ) {
        Text(
            text = "Explore & Search",
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text("Movies, series, genres, or cast…", color = TextSecondary)
            },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = ElectricCyan)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ElevatedCard,
                unfocusedContainerColor = ElevatedCard,
                focusedBorderColor = ElectricCyan,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("search_input"),
        )

        Spacer(Modifier.height(10.dp))

        // Type & Genre filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                val allSelected = selectedMediaType == null
                FilterChip(
                    selected = allSelected,
                    onClick = { onMediaTypeChange(null) },
                    label = { Text("All Types") },
                    colors = chipColors(),
                )
            }
            items(MediaType.entries) { type ->
                FilterChip(
                    selected = selectedMediaType == type,
                    onClick = { onMediaTypeChange(if (selectedMediaType == type) null else type) },
                    label = { Text(type.label) },
                    colors = chipColors(),
                )
            }
            items(genres.drop(1)) { genre ->
                FilterChip(
                    selected = selectedGenre == genre,
                    onClick = { onGenreChange(if (selectedGenre == genre) "All" else genre) },
                    label = { Text(genre) },
                    colors = chipColors(),
                )
            }
        }

        if (languages.size > 2) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(languages) { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { onLanguageChange(lang) },
                        label = { Text(if (lang == "All") "All Languages" else lang) },
                        colors = chipColors(),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        when (titlesState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricCyan)
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(titlesState.message, color = TextSecondary, textAlign = TextAlign.Center)
                }
            }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MovieFilter,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "No matching titles found",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Try clearing filters or searching another genre.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 114.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filtered, key = { it.id }) { title ->
                            PosterCard(
                                title = title,
                                onClick = { onTitleClick(title) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    containerColor = ElevatedCard,
    labelColor = TextSecondary,
    selectedContainerColor = ElectricCyan,
    selectedLabelColor = VoidNavy,
)
