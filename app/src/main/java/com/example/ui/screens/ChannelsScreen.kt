package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.local.ChannelEntity
import com.example.player.PlayerUiState
import com.example.ui.components.AppleTvChannelTile
import com.example.ui.components.AppleTvFilterPill
import com.example.ui.components.AppleTvGlassPillButton
import com.example.ui.components.AppleTvPrimaryPillButton
import com.example.ui.components.AppleTvSearchField
import com.example.ui.components.InlineStreamPlayerCard
import com.example.ui.theme.AppleTvAmber
import com.example.ui.theme.AppleTvFocusWhite
import com.example.ui.theme.AppleTvTextMuted
import com.example.ui.theme.AppleTvTextPrimary
import com.example.ui.theme.AppleTvTextSecondary
import com.example.ui.viewmodel.ChannelsUiState

@Composable
fun ChannelsScreen(
    uiState: ChannelsUiState,
    playerState: PlayerUiState,
    exoPlayer: ExoPlayer,
    playerController: com.example.player.StreamPlayerController,
    favouriteIds: Set<String>,
    onSearchChanged: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onChannelClick: (ChannelEntity) -> Unit,
    onToggleFavourite: (ChannelEntity) -> Unit,
    onRefreshChannels: () -> Unit,
    onSwitchCountryClick: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onRetryPlayer: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onClosePlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val country = uiState.country

    Column(modifier = modifier.fillMaxSize()) {
        if (country == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Public,
                        contentDescription = null,
                        tint = AppleTvFocusWhite,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No country selected",
                        style = MaterialTheme.typography.headlineSmall,
                        color = AppleTvTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Pick any country in Countries to browse its live Apple TV-style channel shelves.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppleTvTextSecondary
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    AppleTvPrimaryPillButton(
                        text = "Browse Countries",
                        icon = Icons.Filled.Public,
                        onClick = onSwitchCountryClick
                    )
                }
            }
            return@Column
        }

        // Inline player when active
        if (playerState.currentChannel != null && !playerState.isFullscreen) {
            InlineStreamPlayerCard(
                playerState = playerState,
                exoPlayer = exoPlayer,
                playerController = playerController,
                isFavourite = playerState.currentChannel.id in favouriteIds,
                onToggleFavourite = { onToggleFavourite(playerState.currentChannel) },
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onRetry = onRetryPlayer,
                onToggleFullscreen = onToggleFullscreen,
                onClose = onClosePlayer,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
            )
        }

        val filtered = uiState.filteredChannels
        val showCategoryShelves = uiState.selectedCategory == "All" &&
            uiState.searchQuery.isBlank() &&
            uiState.categories.size > 2

        when {
            uiState.isLoading && uiState.channels.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = AppleTvFocusWhite)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Tuning ${country.flag} ${country.name}...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = AppleTvTextSecondary
                        )
                    }
                }
            }

            uiState.errorMessage != null && uiState.channels.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Tv,
                            contentDescription = null,
                            tint = AppleTvTextMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = AppleTvTextSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AppleTvPrimaryPillButton(
                                text = "Retry",
                                icon = Icons.Filled.Refresh,
                                onClick = onRefreshChannels
                            )
                            AppleTvGlassPillButton(
                                text = "Countries",
                                icon = Icons.Filled.Public,
                                onClick = onSwitchCountryClick
                            )
                        }
                    }
                }
            }

            showCategoryShelves -> {
                val groupedByCategory = remember(uiState.channels) {
                    uiState.channels
                        .groupBy { it.groupTitle.ifBlank { "General" } }
                        .entries
                        .sortedByDescending { it.value.size }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("channels_list"),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item(key = "channels_header_controls") {
                        ChannelsHeaderAndFilters(
                            countryFlag = country.flag,
                            countryName = country.name,
                            countryRegion = country.region,
                            totalChannels = uiState.channels.size,
                            youtubeCount = uiState.youtubeCount,
                            searchQuery = uiState.searchQuery,
                            categories = uiState.categories,
                            selectedCategory = uiState.selectedCategory,
                            statusMessage = uiState.statusMessage,
                            onSearchChanged = onSearchChanged,
                            onCategorySelected = onCategorySelected,
                            onSwitchCountryClick = onSwitchCountryClick,
                            onRefreshChannels = onRefreshChannels
                        )
                    }

                    groupedByCategory.forEach { (category, items) ->
                        item(key = "channel_shelf_$category") {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = category,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = AppleTvTextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${items.size} channels",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AppleTvTextMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    items(items, key = { it.id }) { channel ->
                                        AppleTvChannelTile(
                                            channelId = channel.id,
                                            name = channel.name,
                                            logoUrl = channel.logoUrl,
                                            groupTitle = channel.groupTitle,
                                            isPlaying = playerState.currentChannel?.id == channel.id,
                                            isFavourite = channel.id in favouriteIds,
                                            isYoutubeOnly = channel.isYoutubeOnly,
                                            onClick = { onChannelClick(channel) },
                                            onToggleFavourite = { onToggleFavourite(channel) },
                                            modifier = Modifier.width(214.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 192.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("channels_list")
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ChannelsHeaderAndFilters(
                            countryFlag = country.flag,
                            countryName = country.name,
                            countryRegion = country.region,
                            totalChannels = uiState.channels.size,
                            youtubeCount = uiState.youtubeCount,
                            searchQuery = uiState.searchQuery,
                            categories = uiState.categories,
                            selectedCategory = uiState.selectedCategory,
                            statusMessage = uiState.statusMessage,
                            onSearchChanged = onSearchChanged,
                            onCategorySelected = onCategorySelected,
                            onSwitchCountryClick = onSwitchCountryClick,
                            onRefreshChannels = onRefreshChannels,
                            horizontalPadding = 0.dp
                        )
                    }

                    if (filtered.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No channels match your filter.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = AppleTvTextSecondary
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { channel ->
                            AppleTvChannelTile(
                                channelId = channel.id,
                                name = channel.name,
                                logoUrl = channel.logoUrl,
                                groupTitle = channel.groupTitle,
                                isPlaying = playerState.currentChannel?.id == channel.id,
                                isFavourite = channel.id in favouriteIds,
                                isYoutubeOnly = channel.isYoutubeOnly,
                                onClick = { onChannelClick(channel) },
                                onToggleFavourite = { onToggleFavourite(channel) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelsHeaderAndFilters(
    countryFlag: String,
    countryName: String,
    countryRegion: String,
    totalChannels: Int,
    youtubeCount: Int,
    searchQuery: String,
    categories: List<String>,
    selectedCategory: String,
    statusMessage: String?,
    onSearchChanged: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onSwitchCountryClick: () -> Unit,
    onRefreshChannels: () -> Unit,
    horizontalPadding: androidx.compose.ui.unit.Dp = 24.dp
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = countryFlag, fontSize = 32.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = countryName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = AppleTvTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = if (youtubeCount > 0) {
                    "$totalChannels live channels ($youtubeCount YouTube) • $countryRegion"
                } else {
                    "$totalChannels live channels • $countryRegion"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppleTvTextSecondary
                )
            }
            AppleTvGlassPillButton(
                text = "Countries",
                icon = Icons.Filled.Public,
                onClick = onSwitchCountryClick,
                modifier = Modifier.testTag("switch_country_button")
            )
            Spacer(modifier = Modifier.width(8.dp))
            AppleTvGlassPillButton(
                text = "Sync",
                icon = Icons.Filled.Refresh,
                onClick = onRefreshChannels,
                modifier = Modifier.testTag("channels_refresh_button")
            )
        }

        AppleTvSearchField(
            query = searchQuery,
            placeholder = "Search channels in $countryName...",
            onQueryChanged = onSearchChanged,
            modifier = Modifier.testTag("channels_search_input")
        )

        if (categories.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { category ->
                    AppleTvFilterPill(
                        label = category,
                        selected = selectedCategory == category,
                        onClick = { onCategorySelected(category) },
                        modifier = Modifier.testTag("category_chip_${category.lowercase()}")
                    )
                }
            }
        }

        statusMessage?.let { status ->
            Surface(
                color = AppleTvAmber.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AppleTvAmber.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.WifiOff,
                        contentDescription = null,
                        tint = AppleTvAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppleTvAmber
                    )
                }
            }
        }
    }
}
