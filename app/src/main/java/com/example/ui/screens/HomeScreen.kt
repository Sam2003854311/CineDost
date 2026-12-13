package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.CuratedCollection
import com.example.data.model.MediaTitle
import com.example.data.model.MediaType
import com.example.data.model.UiState
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistItem
import com.example.ui.components.CinePulseWordmark
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.HeroSpotlightCarousel
import com.example.ui.components.StatusPill
import com.example.ui.components.TitleRailSection
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

private enum class HomeQuickTab(val label: String) {
    ALL("All"),
    MOVIES("Movies"),
    SERIES("Series"),
    VIP("VIP"),
    FREE("Free"),
}

@Composable
fun HomeScreen(
    titlesState: UiState<List<MediaTitle>>,
    collectionsState: UiState<List<CuratedCollection>>,
    watchlistState: UiState<List<WatchlistItem>>,
    watchHistoryState: UiState<List<WatchHistoryEntry>>,
    isAdmin: Boolean,
    isMutating: Boolean,
    onTitleClick: (MediaTitle) -> Unit,
    onWatchClick: (MediaTitle, String) -> Unit,
    onToggleWatchlist: (MediaTitle, Boolean) -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenAddTitle: () -> Unit,
    onSeedCatalog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(HomeQuickTab.ALL) }

    val watchlistIds = remember(watchlistState) {
        (watchlistState as? UiState.Success)?.data?.map { it.titleId }?.toSet() ?: emptySet()
    }
    val historyList = remember(watchHistoryState) {
        (watchHistoryState as? UiState.Success)?.data ?: emptyList()
    }
    val collections = remember(collectionsState) {
        (collectionsState as? UiState.Success)?.data ?: emptyList()
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        modifier = modifier
            .fillMaxSize()
            .background(VoidNavy),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                CinePulseWordmark(showSubtitle = true)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isAdmin) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CinemaGold.copy(alpha = 0.16f),
                            modifier = Modifier
                                .border(1.dp, CinemaGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenAdmin)
                                .testTag("home_admin_shortcut"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = "Open Admin Studio",
                                    tint = CinemaGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Studio",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CinemaGold,
                                )
                            }
                        }
                    } else {
                        StatusPill(label = "HD", color = ElectricCyan)
                    }
                }
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 14.dp),
            ) {
                items(HomeQuickTab.entries) { tab ->
                    val selected = selectedTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { selectedTab = tab },
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                        leadingIcon = if (tab == HomeQuickTab.VIP) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.WorkspacePremium,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ElevatedCard,
                            labelColor = TextSecondary,
                            selectedContainerColor = ElectricCyan,
                            selectedLabelColor = VoidNavy,
                            selectedLeadingIconColor = VoidNavy,
                            iconColor = CinemaGold,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = GlassBorder,
                            selectedBorderColor = ElectricCyan,
                        ),
                        modifier = Modifier.testTag("home_tab_${tab.name.lowercase()}"),
                    )
                }
            }
        }

        when (titlesState) {
            is UiState.Loading -> {
                item {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                    ) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        color = CoralCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp)
                            .border(1.dp, CoralCrimson.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(20.dp),
                        ) {
                            Text(
                                text = "Unable to load catalog",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = titlesState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            is UiState.Success -> {
                val allTitles = titlesState.data
                if (allTitles.isEmpty()) {
                    item {
                        EmptyCatalogCard(
                            isAdmin = isAdmin,
                            isMutating = isMutating,
                            onSeedCatalog = onSeedCatalog,
                            onOpenAddTitle = onOpenAddTitle,
                        )
                    }
                } else {
                    val filteredTitles = allTitles.filter { item ->
                        when (selectedTab) {
                            HomeQuickTab.ALL -> true
                            HomeQuickTab.MOVIES -> item.parsedMediaType == MediaType.MOVIE
                            HomeQuickTab.SERIES -> item.parsedMediaType == MediaType.SERIES
                            HomeQuickTab.VIP -> item.vipRequired
                            HomeQuickTab.FREE -> !item.vipRequired
                        }
                    }

                    val heroTitles = filteredTitles.filter { it.featured }.ifEmpty { filteredTitles.take(4) }

                    item {
                        HeroSpotlightCarousel(
                            featuredTitles = heroTitles,
                            watchlistIds = watchlistIds,
                            onWatchClick = { title -> onWatchClick(title, "") },
                            onDetailClick = onTitleClick,
                            onToggleWatchlist = { title ->
                                onToggleWatchlist(title, watchlistIds.contains(title.id))
                            },
                        )
                        Spacer(Modifier.height(22.dp))
                    }

                    // Continue Watching rail
                    val continuePairs = historyList.mapNotNull { entry ->
                        allTitles.firstOrNull { it.id == entry.titleId }?.let { it to entry }
                    }.take(10)

                    if (continuePairs.isNotEmpty()) {
                        item {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Continue Watching",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                                Spacer(Modifier.height(10.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(continuePairs, key = { it.first.id }) { (title, entry) ->
                                        ContinueWatchingCard(
                                            title = title,
                                            history = entry,
                                            onResumeClick = { onWatchClick(title, entry.episodeId) },
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(22.dp))
                        }
                    }

                    // Curated admin collections
                    items(collections, key = { "col_${it.id}" }) { col ->
                        val colTitles = if (col.genreFilter.isBlank()) {
                            filteredTitles
                        } else {
                            filteredTitles.filter {
                                it.genre.equals(col.genreFilter, ignoreCase = true)
                            }
                        }
                        if (colTitles.isNotEmpty()) {
                            TitleRailSection(
                                heading = col.name,
                                subtitle = col.subtitle,
                                titles = colTitles,
                                onTitleClick = onTitleClick,
                            )
                            Spacer(Modifier.height(22.dp))
                        }
                    }

                    // Genre rails
                    val genres = filteredTitles.map { it.genre }.distinct()
                    items(genres, key = { "genre_$it" }) { genre ->
                        val genreTitles = filteredTitles.filter { it.genre == genre }
                        TitleRailSection(
                            heading = "Top in $genre",
                            titles = genreTitles,
                            onTitleClick = onTitleClick,
                        )
                        Spacer(Modifier.height(22.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCatalogCard(
    isAdmin: Boolean,
    isMutating: Boolean,
    onSeedCatalog: () -> Unit,
    onOpenAddTitle: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 28.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(ElevatedCard)
            .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
            .padding(24.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(ElectricCyan.copy(alpha = 0.14f)),
        ) {
            Icon(
                imageVector = Icons.Filled.MovieCreation,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = if (isAdmin) "Your Streaming Catalog is Ready" else "Catalog Coming Soon",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (isAdmin) {
                "Publish our starter blockbuster catalog with playable HD streams & series episodes in one tap, or add your own title."
            } else {
                "No published movies or series yet. An administrator can publish titles from the Admin Studio."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        if (isAdmin) {
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onSeedCatalog,
                enabled = !isMutating,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = VoidNavy,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("seed_starter_catalog_button"),
            ) {
                if (isMutating) {
                    CircularProgressIndicator(
                        color = VoidNavy,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Publish Starter OTT Catalog",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenAddTitle,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_add_title_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Add Custom Movie or Series",
                    color = TextPrimary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
