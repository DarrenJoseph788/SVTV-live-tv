package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.local.ChannelEntity
import com.example.data.local.FavouriteEntity
import com.example.player.PlayerUiState
import com.example.ui.components.AppleTvPrimaryPillButton
import com.example.ui.components.ChannelLogoAvatar
import com.example.ui.components.InlineStreamPlayerCard
import com.example.ui.theme.AppleTvBlack
import com.example.ui.theme.AppleTvBlue
import com.example.ui.theme.AppleTvBlueContainer
import com.example.ui.theme.AppleTvCharcoal
import com.example.ui.theme.AppleTvFocusWhite
import com.example.ui.theme.AppleTvGlass
import com.example.ui.theme.AppleTvGlassElevated
import com.example.ui.theme.AppleTvHairline
import com.example.ui.theme.AppleTvRed
import com.example.ui.theme.AppleTvTextMuted
import com.example.ui.theme.AppleTvTextPrimary
import com.example.ui.theme.AppleTvTextSecondary
import com.example.ui.viewmodel.FavouritesUiState

@Composable
fun FavouritesScreen(
    uiState: FavouritesUiState,
    playerState: PlayerUiState,
    exoPlayer: ExoPlayer,
    playerController: com.example.player.StreamPlayerController,
    favouriteIds: Set<String>,
    onPlayLastWatched: () -> Unit,
    onPlayFavourite: (FavouriteEntity, List<FavouriteEntity>) -> Unit,
    onRemoveFavourite: (FavouriteEntity) -> Unit,
    onReorderGroup: (List<FavouriteEntity>) -> Unit,
    onBrowseCountries: () -> Unit,
    onToggleCurrentFavourite: (ChannelEntity) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onRetryPlayer: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onClosePlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allFavourites = remember(uiState.groups) { uiState.groups.flatMap { it.items } }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp)
                .padding(horizontal = 24.dp)
        ) {
            if (playerState.currentChannel != null && !playerState.isFullscreen) {
                InlineStreamPlayerCard(
                    playerState = playerState,
                    exoPlayer = exoPlayer,
                    playerController = playerController,
                    isFavourite = playerState.currentChannel.id in favouriteIds,
                    onToggleFavourite = { onToggleCurrentFavourite(playerState.currentChannel) },
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onRetry = onRetryPlayer,
                    onToggleFullscreen = onToggleFullscreen,
                    onClose = onClosePlayer
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Apple TV Up Next / Play Last Watched Hero Card
            val lastWatched = uiState.lastWatched
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = AppleTvCharcoal,
                border = BorderStroke(1.dp, AppleTvHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    AppleTvBlueContainer.copy(alpha = 0.72f),
                                    AppleTvCharcoal,
                                    AppleTvBlack
                                )
                            )
                        )
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (lastWatched != null) {
                        ChannelLogoAvatar(
                            logoUrl = lastWatched.logoUrl,
                            channelName = lastWatched.channelName,
                            modifier = Modifier.size(56.dp)
                        )
                    } else {
                        Surface(
                            color = AppleTvGlassElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AppleTvHairline),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = AppleTvTextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "UP NEXT",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppleTvBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = lastWatched?.channelName ?: "No recent channel",
                            style = MaterialTheme.typography.titleLarge,
                            color = AppleTvFocusWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (lastWatched != null) {
                                "${lastWatched.countryFlag} ${lastWatched.countryName} • ${lastWatched.groupTitle}"
                            } else {
                                "Watch any live channel to enable instant resume"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AppleTvTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    AppleTvPrimaryPillButton(
                        text = "Play last watched",
                        icon = Icons.Filled.PlayArrow,
                        enabled = lastWatched != null,
                        onClick = onPlayLastWatched,
                        modifier = Modifier.testTag("play_last_watched_button")
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Saved Channels",
                    style = MaterialTheme.typography.headlineSmall,
                    color = AppleTvTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Swipe or tap × to remove • Drag or arrows to reorder",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppleTvTextMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (uiState.groups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = AppleTvFocusWhite,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Your Favourites queue is empty",
                            style = MaterialTheme.typography.titleLarge,
                            color = AppleTvTextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap the heart on any channel across any country to pin it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppleTvTextSecondary
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        AppleTvPrimaryPillButton(
                            text = "Browse Countries",
                            icon = Icons.Filled.Public,
                            onClick = onBrowseCountries
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("favourites_list")
                ) {
                    uiState.groups.forEach { group ->
                        item(key = "header_${group.countryCode}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = group.countryFlag, fontSize = 22.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = group.countryName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AppleTvTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = AppleTvGlassElevated,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.5.dp, AppleTvHairline)
                                ) {
                                    Text(
                                        text = "${group.items.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AppleTvTextPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        item(key = "group_items_${group.countryCode}") {
                            ReorderableAppleTvFavouritesGroup(
                                items = group.items,
                                playingChannelId = playerState.currentChannel?.id,
                                onPlay = { fav -> onPlayFavourite(fav, allFavourites) },
                                onRemove = onRemoveFavourite,
                                onReorder = onReorderGroup
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReorderableAppleTvFavouritesGroup(
    items: List<FavouriteEntity>,
    playingChannelId: String?,
    onPlay: (FavouriteEntity) -> Unit,
    onRemove: (FavouriteEntity) -> Unit,
    onReorder: (List<FavouriteEntity>) -> Unit
) {
    var localList by remember(items) { mutableStateOf(items) }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var itemHeightPx by remember { mutableIntStateOf(200) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        localList.forEachIndexed { index, fav ->
            key(fav.channelId) {
                val isDragging = draggingIndex == index
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart) {
                            onRemove(fav)
                            true
                        } else {
                            false
                        }
                    }
                )

                val interactionSource = remember { MutableInteractionSource() }
                val isFocused by interactionSource.collectIsFocusedAsState()
                val focusScale by animateFloatAsState(
                    targetValue = if (isFocused || isDragging) 1.02f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "favFocusScale"
                )

                SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = false,
                    enableDismissFromEndToStart = draggingIndex == -1,
                    backgroundContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp))
                                .background(AppleTvRed.copy(alpha = 0.85f))
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Remove",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Remove from favourites",
                                    tint = Color.White
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .zIndex(if (isDragging || isFocused) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = focusScale
                            scaleY = focusScale
                        }
                        .onSizeChanged { size ->
                            if (size.height > 0) itemHeightPx = size.height
                        }
                ) {
                    val isPlaying = playingChannelId == fav.channelId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .focusable(interactionSource = interactionSource)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { onPlay(fav) }
                            .testTag("favourite_row_${fav.channelId}"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (isPlaying) AppleTvBlueContainer.copy(alpha = 0.45f) else AppleTvGlass,
                        border = BorderStroke(
                            width = if (isDragging || isFocused || isPlaying) 2.dp else 1.dp,
                            color = when {
                                isDragging || isFocused -> AppleTvFocusWhite
                                isPlaying -> AppleTvBlue
                                else -> AppleTvHairline
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChannelLogoAvatar(
                                logoUrl = fav.logoUrl,
                                channelName = fav.channelName
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = fav.channelName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isFocused) AppleTvFocusWhite else AppleTvTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${fav.countryFlag} ${fav.countryName} • ${fav.groupTitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AppleTvTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // TV-remote friendly Up / Down / Remove controls + touch drag handle
                            if (localList.size > 1) {
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val mutable = localList.toMutableList()
                                            val moved = mutable.removeAt(index)
                                            mutable.add(index - 1, moved)
                                            localList = mutable
                                            onReorder(mutable)
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowUpward,
                                        contentDescription = "Move ${fav.channelName} up",
                                        tint = if (index > 0) AppleTvTextPrimary else AppleTvTextMuted.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (index < localList.lastIndex) {
                                            val mutable = localList.toMutableList()
                                            val moved = mutable.removeAt(index)
                                            mutable.add(index + 1, moved)
                                            localList = mutable
                                            onReorder(mutable)
                                        }
                                    },
                                    enabled = index < localList.lastIndex,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDownward,
                                        contentDescription = "Move ${fav.channelName} down",
                                        tint = if (index < localList.lastIndex) AppleTvTextPrimary else AppleTvTextMuted.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onRemove(fav) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove ${fav.channelName}",
                                    tint = AppleTvTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .pointerInput(localList.size, fav.channelId) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggingIndex = localList.indexOfFirst {
                                                    it.channelId == fav.channelId
                                                }
                                                dragOffsetY = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffsetY += dragAmount.y
                                                val threshold = itemHeightPx * 0.65f
                                                val currentIdx = draggingIndex
                                                if (currentIdx >= 0) {
                                                    if (dragOffsetY > threshold && currentIdx < localList.lastIndex) {
                                                        val mutable = localList.toMutableList()
                                                        val item = mutable.removeAt(currentIdx)
                                                        mutable.add(currentIdx + 1, item)
                                                        localList = mutable
                                                        draggingIndex = currentIdx + 1
                                                        dragOffsetY -= itemHeightPx
                                                    } else if (dragOffsetY < -threshold && currentIdx > 0) {
                                                        val mutable = localList.toMutableList()
                                                        val item = mutable.removeAt(currentIdx)
                                                        mutable.add(currentIdx - 1, item)
                                                        localList = mutable
                                                        draggingIndex = currentIdx - 1
                                                        dragOffsetY += itemHeightPx
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                draggingIndex = -1
                                                dragOffsetY = 0f
                                                onReorder(localList)
                                            },
                                            onDragCancel = {
                                                draggingIndex = -1
                                                dragOffsetY = 0f
                                                localList = items
                                            }
                                        )
                                    }
                                    .testTag("drag_handle_${fav.channelId}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DragHandle,
                                    contentDescription = "Drag to reorder ${fav.channelName}",
                                    tint = if (isDragging) AppleTvFocusWhite else AppleTvTextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
