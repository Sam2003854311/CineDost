package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Episode
import com.example.data.model.MediaTitle
import com.example.data.model.MediaType
import com.example.data.model.PublishStatus
import com.example.data.model.UiState
import com.example.data.remote.StarterCatalogPresets
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

private val genreOptions = listOf("Action", "Sci-Fi", "Thriller", "Drama", "Comedy", "Animation", "Documentary", "Sports")
private val languageOptions = listOf("English", "Hindi", "Tamil", "Telugu", "Malayalam", "Korean")
private val ageOptions = listOf("U", "U/A 13+", "U/A 16+", "A")
private val artworkKeys = listOf("scifi" to "Sci-Fi Art", "thriller" to "Noir Art", "action" to "Action Art", "hero" to "Cinema Hero")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminTitleEditorScreen(
    existingTitle: MediaTitle?,
    episodesState: UiState<List<Episode>>,
    isMutating: Boolean,
    onLoadEpisodes: (String) -> Unit,
    onBack: () -> Unit,
    onSaveTitle: (MediaTitle, (String) -> Unit) -> Unit,
    onSaveEpisode: (String, Episode, () -> Unit) -> Unit,
    onDeleteEpisode: (String, String) -> Unit,
) {
    val isEditing = existingTitle != null && existingTitle.id.isNotBlank()

    LaunchedEffect(existingTitle?.id) {
        if (existingTitle != null && existingTitle.id.isNotBlank()) {
            onLoadEpisodes(existingTitle.id)
        }
    }

    var titleText by remember(existingTitle?.id) { mutableStateOf(existingTitle?.title ?: "") }
    var synopsis by remember(existingTitle?.id) { mutableStateOf(existingTitle?.synopsis ?: "") }
    var mediaType by remember(existingTitle?.id) { mutableStateOf(existingTitle?.parsedMediaType ?: MediaType.MOVIE) }
    var genre by remember(existingTitle?.id) { mutableStateOf(existingTitle?.genre ?: "Action") }
    var language by remember(existingTitle?.id) { mutableStateOf(existingTitle?.language ?: "English") }
    var releaseYear by remember(existingTitle?.id) { mutableStateOf((existingTitle?.releaseYear ?: 2026L).toString()) }
    var durationMinutes by remember(existingTitle?.id) { mutableStateOf((existingTitle?.durationMinutes ?: 120L).toString()) }
    var ratingScore by remember(existingTitle?.id) { mutableStateOf((existingTitle?.ratingScore ?: 8.5).toString()) }
    var ageRating by remember(existingTitle?.id) { mutableStateOf(existingTitle?.ageRating ?: "U/A 13+") }
    var posterUrl by remember(existingTitle?.id) { mutableStateOf(existingTitle?.posterUrl ?: "") }
    var backdropUrl by remember(existingTitle?.id) { mutableStateOf(existingTitle?.backdropUrl ?: "") }
    var streamUrl by remember(existingTitle?.id) {
        mutableStateOf(existingTitle?.streamUrl ?: StarterCatalogPresets.sampleStreams.first().url)
    }
    var localArtworkKey by remember(existingTitle?.id) { mutableStateOf(existingTitle?.localArtworkKey ?: "action") }
    var castCsv by remember(existingTitle?.id) { mutableStateOf(existingTitle?.castList?.joinToString(", ") ?: "") }
    var vipRequired by remember(existingTitle?.id) { mutableStateOf(existingTitle?.vipRequired ?: false) }
    var featured by remember(existingTitle?.id) { mutableStateOf(existingTitle?.featured ?: false) }
    var published by remember(existingTitle?.id) {
        mutableStateOf(existingTitle?.isPublished ?: true)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showEpisodeDialog by remember { mutableStateOf(false) }

    val episodes = (episodesState as? UiState.Success)?.data ?: emptyList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp).testTag("editor_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isEditing) "Edit Title" else "New Movie / Series",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
        }

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
            ) {
                if (!validationError.isNullOrBlank()) {
                    item {
                        Surface(
                            color = CoralCrimson.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, CoralCrimson.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                        ) {
                            Text(
                                text = validationError ?: "",
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }

                item {
                    Text("Content Format", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MediaType.entries.forEach { type ->
                            FilterChip(
                                selected = mediaType == type,
                                onClick = { mediaType = type },
                                label = { Text(type.label) },
                                colors = editorChipColors(),
                                modifier = Modifier.testTag("editor_type_${type.wireValue.lowercase()}"),
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = titleText,
                        onValueChange = { titleText = it },
                        label = { Text("Title *") },
                        singleLine = true,
                        colors = editorFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("editor_title_input"),
                    )
                }

                item {
                    OutlinedTextField(
                        value = synopsis,
                        onValueChange = { synopsis = it },
                        label = { Text("Synopsis *") },
                        minLines = 3,
                        maxLines = 5,
                        colors = editorFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("editor_synopsis_input"),
                    )
                }

                item {
                    Text("Genre", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        genreOptions.forEach { option ->
                            FilterChip(
                                selected = genre.equals(option, ignoreCase = true),
                                onClick = { genre = option },
                                label = { Text(option) },
                                colors = editorChipColors(),
                            )
                        }
                    }
                }

                item {
                    Text("Audio Language", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        languageOptions.forEach { option ->
                            FilterChip(
                                selected = language.equals(option, ignoreCase = true),
                                onClick = { language = option },
                                label = { Text(option) },
                                colors = editorChipColors(),
                            )
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = releaseYear,
                            onValueChange = { releaseYear = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("Year") },
                            singleLine = true,
                            colors = editorFieldColors(),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = durationMinutes,
                            onValueChange = { durationMinutes = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Minutes") },
                            singleLine = true,
                            colors = editorFieldColors(),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = ratingScore,
                            onValueChange = { ratingScore = it.take(4) },
                            label = { Text("Score / 10") },
                            singleLine = true,
                            colors = editorFieldColors(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item {
                    Text("Age Rating", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ageOptions.forEach { option ->
                            FilterChip(
                                selected = ageRating == option,
                                onClick = { ageRating = option },
                                label = { Text(option) },
                                colors = editorChipColors(),
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = castCsv,
                        onValueChange = { castCsv = it },
                        label = { Text("Cast (comma-separated)") },
                        singleLine = true,
                        colors = editorFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item {
                    Text("Built-in Fallback Poster Theme", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(artworkKeys) { (key, label) ->
                            FilterChip(
                                selected = localArtworkKey == key,
                                onClick = { localArtworkKey = key },
                                label = { Text(label) },
                                colors = editorChipColors(),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = posterUrl,
                        onValueChange = { posterUrl = it },
                        label = { Text("Custom Poster URL (optional)") },
                        singleLine = true,
                        colors = editorFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = backdropUrl,
                        onValueChange = { backdropUrl = it },
                        label = { Text("Custom Backdrop URL (optional)") },
                        singleLine = true,
                        colors = editorFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item {
                    Text("Video Stream Source (MP4 / HLS .m3u8)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StarterCatalogPresets.sampleStreams) { preset ->
                            FilterChip(
                                selected = streamUrl == preset.url,
                                onClick = { streamUrl = preset.url },
                                label = { Text(preset.label) },
                                leadingIcon = {
                                    Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                colors = editorChipColors(),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = streamUrl,
                        onValueChange = { streamUrl = it },
                        label = { Text("Stream URL") },
                        singleLine = true,
                        colors = editorFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("editor_stream_url_input"),
                    )
                }

                item {
                    Surface(
                        color = ElevatedCard,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            ToggleRow("Publish Live to Viewers", published) { published = it }
                            ToggleRow("Feature in Hero Carousel", featured) { featured = it }
                            ToggleRow("VIP Membership Badge", vipRequired) { vipRequired = it }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            val cleanTitle = titleText.trim()
                            val cleanSynopsis = synopsis.trim()
                            if (cleanTitle.isBlank()) {
                                validationError = "Please enter a title."
                                return@Button
                            }
                            if (cleanSynopsis.isBlank()) {
                                validationError = "Please enter a synopsis."
                                return@Button
                            }
                            validationError = null
                            val parsedYear = (releaseYear.toLongOrNull() ?: 2026L).coerceIn(1900L, 2100L)
                            val parsedDuration = (durationMinutes.toLongOrNull() ?: 120L).coerceIn(1L, 600L)
                            val parsedScore = (ratingScore.toDoubleOrNull() ?: 8.5).coerceIn(0.0, 10.0)
                            val cast = castCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(12)

                            val payload = (existingTitle ?: MediaTitle()).copy(
                                title = cleanTitle,
                                synopsis = cleanSynopsis,
                                mediaType = mediaType.wireValue,
                                genre = genre.ifBlank { "Action" },
                                language = language.ifBlank { "English" },
                                releaseYear = parsedYear,
                                durationMinutes = parsedDuration,
                                ageRating = ageRating.ifBlank { "U/A 13+" },
                                ratingScore = parsedScore,
                                vipRequired = vipRequired,
                                featured = featured,
                                status = if (published) PublishStatus.PUBLISHED.wireValue else PublishStatus.DRAFT.wireValue,
                                posterUrl = posterUrl.trim(),
                                backdropUrl = backdropUrl.trim(),
                                streamUrl = streamUrl.trim(),
                                localArtworkKey = localArtworkKey,
                                castList = cast,
                            )
                            onSaveTitle(payload) { _ ->
                                onBack()
                            }
                        },
                        enabled = !isMutating,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("editor_save_button"),
                    ) {
                        if (isMutating) {
                            CircularProgressIndicator(color = VoidNavy, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        } else {
                            Icon(Icons.Filled.Check, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isEditing) "Update Title" else "Publish Title",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }

                // Episode management for existing Series
                if (isEditing && mediaType == MediaType.SERIES) {
                    item {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Series Episodes (${episodes.size})",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                            )
                            OutlinedButton(
                                onClick = { showEpisodeDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("editor_add_episode_button"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Episode", color = TextPrimary)
                            }
                        }
                    }

                    items(episodes, key = { it.id }) { ep ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElevatedCard)
                                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                        ) {
                            Icon(Icons.Filled.Movie, contentDescription = null, tint = ElectricCyan)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "S${ep.seasonNumber} E${ep.episodeNumber} • ${ep.episodeTitle}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = "${ep.durationMinutes} min • ${ep.status}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ep.status == PublishStatus.PUBLISHED.wireValue) EmeraldLive else CinemaGold,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteEpisode(existingTitle.id, ep.id) },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete episode", tint = CoralCrimson)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEpisodeDialog && existingTitle != null) {
        AddEpisodeDialog(
            nextEpisodeNumber = (episodes.maxOfOrNull { it.episodeNumber } ?: 0L) + 1L,
            isMutating = isMutating,
            onDismiss = { showEpisodeDialog = false },
            onSave = { ep ->
                onSaveEpisode(existingTitle.id, ep) { showEpisodeDialog = false }
            },
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = ElectricCyan),
        )
    }
}

@Composable
private fun AddEpisodeDialog(
    nextEpisodeNumber: Long,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onSave: (Episode) -> Unit,
) {
    var season by remember { mutableStateOf("1") }
    var epNum by remember { mutableStateOf(nextEpisodeNumber.toString()) }
    var epTitle by remember { mutableStateOf("") }
    var synopsis by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("45") }
    var streamUrl by remember { mutableStateOf(StarterCatalogPresets.sampleStreams.first().url) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = { Text("Add Episode", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = season,
                        onValueChange = { season = it.filter { c -> c.isDigit() } },
                        label = { Text("Season") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = epNum,
                        onValueChange = { epNum = it.filter { c -> c.isDigit() } },
                        label = { Text("Episode") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it.filter { c -> c.isDigit() } },
                        label = { Text("Min") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = epTitle,
                    onValueChange = { epTitle = it },
                    label = { Text("Episode Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = synopsis,
                    onValueChange = { synopsis = it },
                    label = { Text("Summary") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = streamUrl,
                    onValueChange = { streamUrl = it },
                    label = { Text("Stream URL *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Episode(
                            seasonNumber = (season.toLongOrNull() ?: 1L).coerceIn(1L, 50L),
                            episodeNumber = (epNum.toLongOrNull() ?: 1L).coerceIn(1L, 500L),
                            episodeTitle = epTitle.trim(),
                            synopsis = synopsis.trim(),
                            durationMinutes = (duration.toLongOrNull() ?: 45L).coerceIn(1L, 300L),
                            streamUrl = streamUrl.trim(),
                            status = PublishStatus.PUBLISHED.wireValue,
                        )
                    )
                },
                enabled = !isMutating && epTitle.isNotBlank() && streamUrl.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
            ) {
                Text("Save Episode", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}

@Composable
private fun editorFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = ElevatedCard,
    unfocusedContainerColor = ElevatedCard,
    focusedBorderColor = ElectricCyan,
    unfocusedBorderColor = GlassBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = ElectricCyan,
    unfocusedLabelColor = TextSecondary,
)

@Composable
private fun editorChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = ElevatedCard,
    labelColor = TextSecondary,
    selectedContainerColor = ElectricCyan,
    selectedLabelColor = VoidNavy,
)
