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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.data.model.MediaTitle
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistItem
import com.example.data.remote.signOutUser
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.PosterCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

private val preferredLanguages = listOf("All", "English", "Hindi", "Tamil", "Telugu", "Malayalam")

@Composable
fun MySpaceScreen(
    userDisplayName: String,
    userEmail: String?,
    userPhotoUrl: String?,
    userUid: String,
    isAdmin: Boolean,
    userProfileState: UiState<UserProfile?>,
    titlesState: UiState<List<MediaTitle>>,
    watchlistState: UiState<List<WatchlistItem>>,
    watchHistoryState: UiState<List<WatchHistoryEntry>>,
    onUpdatePreferredLanguage: (String) -> Unit,
    onTitleClick: (MediaTitle) -> Unit,
    onResumeClick: (MediaTitle, String) -> Unit,
    onOpenAdminStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val allTitles = (titlesState as? UiState.Success)?.data ?: emptyList()
    val watchlistIds = ((watchlistState as? UiState.Success)?.data ?: emptyList()).map { it.titleId }.toSet()
    val watchlistTitles = allTitles.filter { watchlistIds.contains(it.id) }
    val historyEntries = (watchHistoryState as? UiState.Success)?.data ?: emptyList()
    val continuePairs = historyEntries.mapNotNull { entry ->
        allTitles.firstOrNull { it.id == entry.titleId }?.let { it to entry }
    }
    val currentLanguage = (userProfileState as? UiState.Success)?.data?.preferredLanguage ?: "All"

    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        modifier = modifier
            .fillMaxSize()
            .background(VoidNavy),
    ) {
        item {
            Text(
                text = "My Space",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }

        // User Profile Card
        item {
            Surface(
                color = ElevatedCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .border(1.dp, GlassBorder, RoundedCornerShape(18.dp)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp),
                ) {
                    if (!userPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userPhotoUrl,
                            contentDescription = userDisplayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .border(2.dp, ElectricCyan, CircleShape),
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(ElectricCyan.copy(alpha = 0.16f)),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = userDisplayName.ifBlank { "CinePulse Member" },
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                            )
                            if (isAdmin) {
                                StatusPill(label = "ADMIN", color = CinemaGold)
                            }
                        }
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                        Text(
                            text = "UID: ${userUid.take(10)}…",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Admin Studio Shortcut Card
        if (isAdmin) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CinemaGold.copy(alpha = 0.12f))
                        .border(1.dp, CinemaGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenAdminStudio)
                        .padding(16.dp)
                        .testTag("myspace_open_admin_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Admin Studio Console",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        Text(
                            text = "Manage movies, series episodes, hero spotlights & access",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = CinemaGold,
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }

        // Preferred Language Selector
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Preferred Language",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(preferredLanguages) { lang ->
                        val selected = currentLanguage.equals(lang, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdatePreferredLanguage(lang) },
                            label = { Text(lang) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ElevatedCard,
                                labelColor = TextSecondary,
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = VoidNavy,
                            ),
                        )
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }

        // Watchlist Section
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "My Watchlist (${watchlistTitles.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (watchlistTitles.isEmpty()) {
                    Surface(
                        color = ElevatedCard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp)),
                    ) {
                        Text(
                            text = "Tap + Watchlist on any movie or series to save it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(watchlistTitles, key = { it.id }) { title ->
                            PosterCard(
                                title = title,
                                onClick = { onTitleClick(title) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }

        // Continue Watching Section
        if (continuePairs.isNotEmpty()) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Watch History",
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
                                onResumeClick = { onResumeClick(title, entry.episodeId) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(26.dp))
            }
        }

        // Sign Out Button
        item {
            OutlinedButton(
                onClick = { signOutUser(credentialManager, scope) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(50.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = CoralCrimson,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Sign Out",
                    color = CoralCrimson,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
