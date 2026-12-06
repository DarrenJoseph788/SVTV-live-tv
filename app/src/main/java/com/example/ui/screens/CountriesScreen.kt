package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.local.CountryEntity
import com.example.data.model.RegionLookup
import com.example.ui.components.AppleTvFilterPill
import com.example.ui.components.AppleTvGlassPillButton
import com.example.ui.components.AppleTvPrimaryPillButton
import com.example.ui.components.AppleTvSearchField
import com.example.ui.theme.AppleTvAmber
import com.example.ui.theme.AppleTvBlack
import com.example.ui.theme.AppleTvBlue
import com.example.ui.theme.AppleTvBlueContainer
import com.example.ui.theme.AppleTvCharcoal
import com.example.ui.theme.AppleTvFocusWhite
import com.example.ui.theme.AppleTvGlass
import com.example.ui.theme.AppleTvGlassElevated
import com.example.ui.theme.AppleTvHairline
import com.example.ui.theme.AppleTvTextMuted
import com.example.ui.theme.AppleTvTextPrimary
import com.example.ui.theme.AppleTvTextSecondary
import com.example.ui.viewmodel.CountriesUiState

@Composable
fun CountriesScreen(
    uiState: CountriesUiState,
    lastCountryCode: String?,
    onSearchChanged: (String) -> Unit,
    onRegionSelected: (String) -> Unit,
    onCountryClick: (CountryEntity) -> Unit,
    onRandomChannelClick: () -> Unit,
    onRefreshClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val regionChips = listOf("All") + RegionLookup.filterRegions
    val filtered = uiState.filteredCountries
    val lastCountry = remember(uiState.countries, lastCountryCode) {
        lastCountryCode?.let { code ->
            uiState.countries.firstOrNull { it.code.equals(code, ignoreCase = true) }
        }
    }
    val showShelfMode = uiState.selectedRegion == "All" && uiState.searchQuery.isBlank()

    Column(modifier = modifier.fillMaxSize()) {
        when {
            uiState.isLoading && uiState.countries.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = AppleTvFocusWhite)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Loading Apple TV Guide...",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppleTvTextSecondary
                        )
                    }
                }
            }

            uiState.errorMessage != null && uiState.countries.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.WifiOff,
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
                        AppleTvPrimaryPillButton(
                            text = "Retry",
                            icon = Icons.Filled.Refresh,
                            onClick = onRefreshClick
                        )
                    }
                }
            }

            showShelfMode -> {
                val groupedByRegion = remember(uiState.countries) {
                    RegionLookup.filterRegions.mapNotNull { region ->
                        val items = uiState.countries.filter { it.region == region }
                        if (items.isNotEmpty()) region to items else null
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("countries_shelves"),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    item(key = "hero_stage") {
                        AppleTvCountriesHeroStage(
                            countriesCount = uiState.countries.size,
                            lastCountry = lastCountry,
                            isPickingRandom = uiState.isPickingRandom,
                            onRandomChannelClick = onRandomChannelClick,
                            onResumeLastCountry = { lastCountry?.let(onCountryClick) },
                            onRefreshClick = onRefreshClick
                        )
                    }

                    item(key = "filter_bar") {
                        CountriesFilterStrip(
                            searchQuery = uiState.searchQuery,
                            selectedRegion = uiState.selectedRegion,
                            regionChips = regionChips,
                            statusMessage = uiState.statusMessage,
                            onSearchChanged = onSearchChanged,
                            onRegionSelected = onRegionSelected
                        )
                    }

                    groupedByRegion.forEach { (region, items) ->
                        item(key = "shelf_$region") {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = region,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = AppleTvTextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${items.size} countries",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AppleTvTextMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    items(items, key = { it.code }) { country ->
                                        AppleTvCountryTile(
                                            country = country,
                                            isLastSelected = lastCountryCode.equals(
                                                country.code,
                                                ignoreCase = true
                                            ),
                                            onClick = { onCountryClick(country) },
                                            modifier = Modifier.width(210.dp)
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
                    columns = GridCells.Adaptive(minSize = 188.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("countries_grid")
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        CountriesFilterStrip(
                            searchQuery = uiState.searchQuery,
                            selectedRegion = uiState.selectedRegion,
                            regionChips = regionChips,
                            statusMessage = uiState.statusMessage,
                            onSearchChanged = onSearchChanged,
                            onRegionSelected = onRegionSelected,
                            horizontalPadding = 0.dp
                        )
                    }

                    if (filtered.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Filled.Public,
                                        contentDescription = null,
                                        tint = AppleTvTextMuted,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "No matching countries",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AppleTvTextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.code }) { country ->
                            AppleTvCountryTile(
                                country = country,
                                isLastSelected = lastCountryCode.equals(
                                    country.code,
                                    ignoreCase = true
                                ),
                                onClick = { onCountryClick(country) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleTvCountriesHeroStage(
    countriesCount: Int,
    lastCountry: CountryEntity?,
    isPickingRandom: Boolean,
    onRandomChannelClick: () -> Unit,
    onResumeLastCountry: () -> Unit,
    onRefreshClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(26.dp),
        color = AppleTvCharcoal,
        border = BorderStroke(1.dp, AppleTvHairline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            AppleTvBlueContainer.copy(alpha = 0.85f),
                            AppleTvCharcoal,
                            AppleTvBlack
                        )
                    )
                )
                .padding(horizontal = 26.dp, vertical = 26.dp)
        ) {
            if (lastCountry != null) {
                Text(
                    text = lastCountry.flag,
                    fontSize = 96.sp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .alpha(0.22f)
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = AppleTvBlue.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "LIVE TV GUIDE",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppleTvFocusWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "$countriesCount Countries • Offline Cached",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppleTvTextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (lastCountry != null) {
                        "Continue with ${lastCountry.flag} ${lastCountry.name}"
                    } else {
                        "Watch Free Live TV Worldwide"
                    },
                    style = MaterialTheme.typography.displaySmall,
                    color = AppleTvFocusWhite,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Browse curated community streams across Africa, Americas, Asia, Europe, and Oceania.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppleTvTextSecondary
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppleTvPrimaryPillButton(
                        text = if (isPickingRandom) "Tuning..." else "Random Channel",
                        icon = Icons.Filled.Shuffle,
                        isLoading = isPickingRandom,
                        onClick = onRandomChannelClick,
                        modifier = Modifier.testTag("random_channel_button")
                    )

                    if (lastCountry != null) {
                        AppleTvGlassPillButton(
                            text = "Open ${lastCountry.code}",
                            icon = Icons.Filled.PlayArrow,
                            onClick = onResumeLastCountry,
                            modifier = Modifier.testTag("resume_last_country_button")
                        )
                    } else {
                        AppleTvGlassPillButton(
                            text = "Refresh",
                            icon = Icons.Filled.Refresh,
                            onClick = onRefreshClick,
                            modifier = Modifier.testTag("countries_refresh_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CountriesFilterStrip(
    searchQuery: String,
    selectedRegion: String,
    regionChips: List<String>,
    statusMessage: String?,
    onSearchChanged: (String) -> Unit,
    onRegionSelected: (String) -> Unit,
    horizontalPadding: androidx.compose.ui.unit.Dp = 24.dp
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AppleTvSearchField(
            query = searchQuery,
            placeholder = "Search countries or ISO code...",
            onQueryChanged = onSearchChanged,
            modifier = Modifier.testTag("countries_search_input")
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(regionChips) { region ->
                AppleTvFilterPill(
                    label = region,
                    selected = selectedRegion == region,
                    onClick = { onRegionSelected(region) },
                    modifier = Modifier.testTag("region_chip_${region.lowercase()}")
                )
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

@Composable
private fun AppleTvCountryTile(
    country: CountryEntity,
    isLastSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "countryTileScale"
    )

    Column(
        modifier = modifier
            .zIndex(if (isFocused) 1f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("country_card_${country.code}")
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .focusable(interactionSource = interactionSource)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            shape = RoundedCornerShape(16.dp),
            color = AppleTvCharcoal,
            shadowElevation = if (isFocused) 16.dp else 4.dp,
            border = BorderStroke(
                width = when {
                    isFocused -> 2.5.dp
                    isLastSelected -> 1.8.dp
                    else -> 1.dp
                },
                color = when {
                    isFocused -> AppleTvFocusWhite
                    isLastSelected -> AppleTvBlue
                    else -> AppleTvHairline
                }
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isLastSelected) {
                                listOf(
                                    AppleTvBlueContainer.copy(alpha = 0.7f),
                                    AppleTvCharcoal,
                                    AppleTvBlack
                                )
                            } else {
                                listOf(
                                    AppleTvGlassElevated.copy(alpha = 0.7f),
                                    AppleTvCharcoal,
                                    AppleTvBlack
                                )
                            }
                        )
                    )
                    .padding(12.dp)
            ) {
                Text(
                    text = country.flag,
                    fontSize = 44.sp,
                    modifier = Modifier.align(Alignment.Center)
                )

                Surface(
                    color = AppleTvBlack.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, AppleTvHairline),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = country.channelCount?.let { "$it ch" } ?: country.code,
                        style = MaterialTheme.typography.labelSmall,
                        color = AppleTvTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (isLastSelected) {
                    Surface(
                        color = AppleTvBlue,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "RECENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = country.name,
            style = MaterialTheme.typography.titleSmall,
            color = if (isFocused) AppleTvFocusWhite else AppleTvTextPrimary,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = country.region,
            style = MaterialTheme.typography.bodySmall,
            color = AppleTvTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
