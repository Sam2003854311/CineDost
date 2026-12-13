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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminRecord
import com.example.data.model.CuratedCollection
import com.example.data.model.MediaTitle
import com.example.data.model.UiState
import com.example.ui.components.StatusPill
import com.example.ui.components.TitleArtworkImage
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    currentUid: String,
    adminTitlesState: UiState<List<MediaTitle>>,
    adminCollectionsState: UiState<List<CuratedCollection>>,
    adminRecordsState: UiState<List<AdminRecord>>,
    isMutating: Boolean,
    onAddTitle: () -> Unit,
    onEditTitle: (String) -> Unit,
    onToggleFeatured: (MediaTitle) -> Unit,
    onToggleStatus: (MediaTitle) -> Unit,
    onToggleVip: (MediaTitle) -> Unit,
    onDeleteTitle: (String) -> Unit,
    onSaveCollection: (CuratedCollection, () -> Unit) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onGrantAdmin: (String, String, () -> Unit) -> Unit,
    onRevokeAdmin: (String) -> Unit,
    onSeedCatalog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!isAdmin) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .background(VoidNavy)
                .padding(24.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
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
                        .background(CinemaGold.copy(alpha = 0.14f)),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Admin Studio Restricted",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Catalog publishing and admin operations require an authorized admin account. Ask the studio owner to grant access to your UID below:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = VoidNavy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, GlassBorder, RoundedCornerShape(10.dp)),
                ) {
                    Text(
                        text = currentUid,
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var catalogSearch by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var pendingDeleteTitle by remember { mutableStateOf<MediaTitle?>(null) }
    var editingCollection by remember { mutableStateOf<CuratedCollection?>(null) }
    var showCollectionDialog by remember { mutableStateOf(false) }

    val titles = (adminTitlesState as? UiState.Success)?.data ?: emptyList()
    val collections = (adminCollectionsState as? UiState.Success)?.data ?: emptyList()
    val admins = (adminRecordsState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        containerColor = VoidNavy,
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = onAddTitle,
                    containerColor = ElectricCyan,
                    contentColor = VoidNavy,
                    modifier = Modifier.testTag("admin_add_title_fab"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add new movie or series")
                }
            } else if (selectedTab == 1) {
                FloatingActionButton(
                    onClick = {
                        editingCollection = CuratedCollection()
                        showCollectionDialog = true
                    },
                    containerColor = CinemaGold,
                    contentColor = VoidNavy,
                    modifier = Modifier.testTag("admin_add_collection_fab"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add curated collection")
                }
            }
        },
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Top Studio Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = CinemaGold,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Admin Studio",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Catalog, Hero Spotlights & RBAC",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSeedCatalog,
                    enabled = !isMutating,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("admin_seed_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Seed Demo", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                }
            }

            // KPI Metrics Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                KpiTile(
                    label = "Total",
                    value = titles.size.toString(),
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f),
                )
                KpiTile(
                    label = "Live",
                    value = titles.count { it.isPublished }.toString(),
                    accent = EmeraldLive,
                    modifier = Modifier.weight(1f),
                )
                KpiTile(
                    label = "VIP",
                    value = titles.count { it.vipRequired }.toString(),
                    accent = CinemaGold,
                    modifier = Modifier.weight(1f),
                )
                KpiTile(
                    label = "Rails",
                    value = collections.size.toString(),
                    accent = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))

            val tabLabels = listOf("Catalog", "Collections", "Access")
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MidnightSlate,
                contentColor = ElectricCyan,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = ElectricCyan,
                    )
                },
            ) {
                tabLabels.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == idx) ElectricCyan else TextSecondary,
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_${label.lowercase()}"),
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    val filteredTitles = remember(titles, catalogSearch, statusFilter) {
                        val q = catalogSearch.trim()
                        titles.filter { item ->
                            val matchesSearch = q.isEmpty() ||
                                item.title.contains(q, ignoreCase = true) ||
                                item.genre.contains(q, ignoreCase = true)
                            val matchesStatus = when (statusFilter) {
                                "PUBLISHED" -> item.isPublished
                                "DRAFT" -> !item.isPublished
                                "FEATURED" -> item.featured
                                else -> true
                            }
                            matchesSearch && matchesStatus
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item {
                            OutlinedTextField(
                                value = catalogSearch,
                                onValueChange = { catalogSearch = it },
                                placeholder = { Text("Filter catalog titles…", color = TextSecondary) },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = ElectricCyan) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = ElevatedCard,
                                    unfocusedContainerColor = ElevatedCard,
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("admin_catalog_search"),
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("ALL" to "All", "PUBLISHED" to "Published", "DRAFT" to "Drafts", "FEATURED" to "Hero").forEach { (key, label) ->
                                    FilterChip(
                                        selected = statusFilter == key,
                                        onClick = { statusFilter = key },
                                        label = { Text(label) },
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

                        if (adminTitlesState is UiState.Loading) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = ElectricCyan)
                                }
                            }
                        } else if (filteredTitles.isEmpty()) {
                            item {
                                Surface(
                                    color = ElevatedCard,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(24.dp),
                                    ) {
                                        Icon(Icons.Filled.Movie, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(36.dp))
                                        Spacer(Modifier.height(8.dp))
                                        Text("No titles in this view", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(
                                            "Tap + to create a movie or series, or Seed Demo above.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        } else {
                            items(filteredTitles, key = { it.id }) { item ->
                                AdminCatalogRow(
                                    title = item,
                                    onEdit = { onEditTitle(item.id) },
                                    onToggleFeatured = { onToggleFeatured(item) },
                                    onToggleStatus = { onToggleStatus(item) },
                                    onToggleVip = { onToggleVip(item) },
                                    onDelete = { pendingDeleteTitle = item },
                                )
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (collections.isEmpty()) {
                            item {
                                Surface(
                                    color = ElevatedCard,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(24.dp),
                                    ) {
                                        Icon(Icons.Filled.CollectionsBookmark, contentDescription = null, tint = CinemaGold, modifier = Modifier.size(36.dp))
                                        Spacer(Modifier.height(8.dp))
                                        Text("No Curated Home Rails", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(
                                            "Create curated rails to feature specific genres on the Home feed.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        } else {
                            items(collections, key = { it.id }) { col ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(ElevatedCard)
                                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                                        .clickable {
                                            editingCollection = col
                                            showCollectionDialog = true
                                        }
                                        .padding(14.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(col.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            StatusPill(
                                                label = if (col.active) "ACTIVE" else "HIDDEN",
                                                color = if (col.active) EmeraldLive else TextSecondary,
                                            )
                                        }
                                        if (col.subtitle.isNotBlank()) {
                                            Text(col.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                        }
                                        Text(
                                            text = "Order: ${col.sortOrder} • Filter: ${col.genreFilter.ifBlank { "All Genres" }}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ElectricCyan,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteCollection(col.id) },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete collection", tint = CoralCrimson)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    AdminAccessTab(
                        currentUid = currentUid,
                        admins = admins,
                        isMutating = isMutating,
                        onGrantAdmin = onGrantAdmin,
                        onRevokeAdmin = onRevokeAdmin,
                    )
                }
            }
        }
    }

    pendingDeleteTitle?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTitle = null },
            containerColor = ElevatedCard,
            title = { Text("Delete \"${target.title}\"?", color = TextPrimary) },
            text = {
                Text(
                    "This permanently removes the title and any episodes from the cloud catalog.",
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTitle(target.id)
                        pendingDeleteTitle = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralCrimson),
                ) {
                    Text("Delete", color = TextPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTitle = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }

    if (showCollectionDialog) {
        CollectionEditorDialog(
            initial = editingCollection ?: CuratedCollection(),
            isMutating = isMutating,
            onDismiss = { showCollectionDialog = false },
            onSave = { updated ->
                onSaveCollection(updated) { showCollectionDialog = false }
            },
        )
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ElevatedCard)
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = accent,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )
    }
}

@Composable
private fun AdminCatalogRow(
    title: MediaTitle,
    onEdit: () -> Unit,
    onToggleFeatured: () -> Unit,
    onToggleStatus: () -> Unit,
    onToggleVip: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ElevatedCard)
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TitleArtworkImage(
                title = title,
                useBackdrop = false,
                modifier = Modifier
                    .size(width = 62.dp, height = 88.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StatusPill(
                        label = if (title.isPublished) "LIVE" else "DRAFT",
                        color = if (title.isPublished) EmeraldLive else CinemaGold,
                    )
                    Text(
                        text = title.parsedMediaType.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = title.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${title.genre} • ${title.language} • ${title.releaseYear}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(48.dp).testTag("admin_edit_title_${title.id}"),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit ${title.title}", tint = ElectricCyan)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp).testTag("admin_delete_title_${title.id}"),
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete ${title.title}", tint = CoralCrimson)
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            QuickActionChip(
                label = if (title.featured) "Hero On" else "Hero Off",
                icon = Icons.Filled.Star,
                active = title.featured,
                activeColor = ElectricCyan,
                onClick = onToggleFeatured,
                modifier = Modifier.weight(1f),
            )
            QuickActionChip(
                label = if (title.vipRequired) "VIP" else "Free",
                icon = Icons.Filled.WorkspacePremium,
                active = title.vipRequired,
                activeColor = CinemaGold,
                onClick = onToggleVip,
                modifier = Modifier.weight(1f),
            )
            QuickActionChip(
                label = if (title.isPublished) "Published" else "Draft",
                icon = if (title.isPublished) Icons.Filled.Public else Icons.Filled.VisibilityOff,
                active = title.isPublished,
                activeColor = EmeraldLive,
                onClick = onToggleStatus,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) activeColor.copy(alpha = 0.16f) else VoidNavy)
            .border(1.dp, if (active) activeColor.copy(alpha = 0.55f) else GlassBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) activeColor else TextSecondary,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) activeColor else TextSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun AdminAccessTab(
    currentUid: String,
    admins: List<AdminRecord>,
    isMutating: Boolean,
    onGrantAdmin: (String, String, () -> Unit) -> Unit,
    onRevokeAdmin: (String) -> Unit,
) {
    var targetUid by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                color = ElevatedCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Grant Admin Privileges", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Add another team member's Firebase UID to grant Admin Studio access. Your UID: $currentUid",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = targetUid,
                        onValueChange = { targetUid = it },
                        label = { Text("Firebase User UID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_grant_uid_input"),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Role Note (e.g. Content Editor)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onGrantAdmin(targetUid, note) {
                                targetUid = ""
                                note = ""
                            }
                        },
                        enabled = !isMutating && targetUid.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_grant_button"),
                    ) {
                        Text("Grant Admin Access", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(admins, key = { it.id }) { admin ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ElevatedCard)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(admin.adminUid, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    if (admin.note.isNotBlank()) {
                        Text(admin.note, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
                IconButton(onClick = { onRevokeAdmin(admin.adminUid) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Revoke admin", tint = CoralCrimson)
                }
            }
        }
    }
}

@Composable
private fun CollectionEditorDialog(
    initial: CuratedCollection,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onSave: (CuratedCollection) -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var subtitle by remember { mutableStateOf(initial.subtitle) }
    var genreFilter by remember { mutableStateOf(initial.genreFilter) }
    var sortOrder by remember { mutableStateOf(initial.sortOrder.toString()) }
    var active by remember { mutableStateOf(initial.active) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = {
            Text(
                if (initial.id.isBlank()) "New Curated Rail" else "Edit Curated Rail",
                color = TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Rail Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtitle (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = genreFilter,
                    onValueChange = { genreFilter = it },
                    label = { Text("Genre Filter (blank = all)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = sortOrder,
                    onValueChange = { sortOrder = it.filter { c -> c.isDigit() } },
                    label = { Text("Sort Order (0-100)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Visible on Home Feed", color = TextPrimary)
                    Switch(
                        checked = active,
                        onCheckedChange = { active = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = ElectricCyan),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name,
                            subtitle = subtitle,
                            genreFilter = genreFilter,
                            sortOrder = (sortOrder.toLongOrNull() ?: 0L).coerceIn(0L, 100L),
                            active = active,
                        )
                    )
                },
                enabled = !isMutating && name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = VoidNavy),
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}
