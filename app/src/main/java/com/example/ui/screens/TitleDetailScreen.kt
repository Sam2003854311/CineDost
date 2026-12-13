package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Episode
import com.example.data.model.MediaTitle
import com.example.data.model.MediaType
import com.example.data.model.UiState
import com.example.data.model.WatchHistoryEntry
import com.example.ui.components.TierBadge
import com.example.ui.components.TitleArtworkImage
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TitleDetailScreen(
    title: MediaTitle?,
    episodesState: UiState<List<Episode>>,
    isInWatchlist: Boolean,
    watchHistory: WatchHistoryEntry?,
    isAdmin: Boolean,
    onLoadEpisodes: (String) -> Unit,
    onBack: () -> Unit,
    onWatch: (titleId: String, episodeId: String) -> Unit,
    onToggleWatchlist: () -> Unit,
    onEditInAdmin: (String) -> Unit,
) {
    if (title == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().background(VoidNavy),
        ) {
            CircularProgressIndicator(color = ElectricCyan)
        }
        return
    }

    LaunchedEffect(title.id) {
        if (title.parsedMediaType == MediaType.SERIES) {
            onLoadEpisodes(title.id)
        }
    }

    val episodes = (episodesState as? UiState.Success)?.data ?: emptyList()
    val seasons = remember(episodes) {
        episodes.map { it.seasonNumber }.distinct().sorted().ifEmpty { listOf(1L) }
    }
    var selectedSeason by remember(seasons) { mutableLongStateOf(seasons.first()) }
    val seasonEpisodes = remember(episodes, selectedSeason) {
        episodes.filter { it.seasonNumber == selectedSeason }
    }

    val firstEpisodeId = remember(episodes, watchHistory) {
        watchHistory?.episodeId?.takeIf { id -> episodes.any { it.id == id } }
            ?: episodes.firstOrNull()?.id
            ?: ""
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 36.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .navigationBarsPadding(),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
            ) {
                TitleArtworkImage(
                    title = title,
                    useBackdrop = true,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    VoidNavy.copy(alpha = 0.55f),
                                    Color.Transparent,
                                    VoidNavy.copy(alpha = 0.85f),
                                    VoidNavy,
                                )
                            )
                        )
                )

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(VoidNavy.copy(alpha = 0.65f))
                            .testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary,
                        )
                    }
                    if (isAdmin) {
                        IconButton(
                            onClick = { onEditInAdmin(title.id) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(VoidNavy.copy(alpha = 0.65f))
                                .testTag("detail_admin_edit_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit in Admin Studio",
                                tint = CinemaGold,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TierBadge(vipRequired = title.vipRequired)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ElevatedCard,
                        ) {
                            Text(
                                text = title.parsedMediaType.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = CinemaGold,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = String.format("%.1f", title.ratingScore),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = title.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${title.releaseYear}  •  ${title.formattedDuration()}  •  ${title.language}  •  ${title.ageRating}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val resumeAvailable = watchHistory != null && watchHistory.positionMs > 5_000L && !watchHistory.completed
                    Button(
                        onClick = { onWatch(title.id, firstEpisodeId) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = VoidNavy,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("detail_watch_button"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (resumeAvailable) "Resume Watching" else "Watch Now",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleWatchlist,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("detail_watchlist_button"),
                    ) {
                        Icon(
                            imageVector = if (isInWatchlist) Icons.Filled.Check else Icons.Filled.Add,
                            contentDescription = if (isInWatchlist) "In Watchlist" else "Add to Watchlist",
                            tint = if (isInWatchlist) ElectricCyan else TextPrimary,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isInWatchlist) "Saved" else "Watchlist",
                            color = TextPrimary,
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text(
                    text = title.synopsis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )

                if (title.castList.isNotEmpty()) {
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "Cast & Creators",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        title.castList.forEach { member ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ElevatedCard,
                                modifier = Modifier.border(1.dp, GlassBorder, RoundedCornerShape(10.dp)),
                            ) {
                                Text(
                                    text = member,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (title.parsedMediaType == MediaType.SERIES) {
            item {
                Column(modifier = Modifier.padding(top = 24.dp, start = 16.dp, end = 16.dp)) {
                    Text(
                        text = "Episodes",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(seasons) { season ->
                            val selected = selectedSeason == season
                            FilterChip(
                                selected = selected,
                                onClick = { selectedSeason = season },
                                label = { Text("Season $season") },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ElevatedCard,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = VoidNavy,
                                ),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }

            if (episodesState is UiState.Loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
            } else if (seasonEpisodes.isEmpty()) {
                item {
                    Text(
                        text = "No episodes published for Season $selectedSeason yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            } else {
                items(seasonEpisodes, key = { it.id }) { ep ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ElevatedCard)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .clickable { onWatch(title.id, ep.id) }
                            .padding(12.dp)
                            .testTag("episode_card_${ep.id}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ElectricCyan.copy(alpha = 0.16f)),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Play episode ${ep.episodeNumber}",
                                tint = ElectricCyan,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "E${ep.episodeNumber} • ${ep.episodeTitle}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (ep.synopsis.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = ep.synopsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${ep.durationMinutes} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan,
                            )
                        }
                    }
                }
            }
        }
    }
}
