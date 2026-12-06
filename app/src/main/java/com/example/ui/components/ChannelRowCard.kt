package com.example.ui.components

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.SubcomposeAsyncImage
import com.example.ui.theme.AppleTvBlack
import com.example.ui.theme.AppleTvBlue
import com.example.ui.theme.AppleTvCharcoal
import com.example.ui.theme.AppleTvFocusBlack
import com.example.ui.theme.AppleTvFocusWhite
import com.example.ui.theme.AppleTvGlassElevated
import com.example.ui.theme.AppleTvHairline
import com.example.ui.theme.AppleTvRed
import com.example.ui.theme.AppleTvTextPrimary
import com.example.ui.theme.AppleTvTextSecondary

@Composable
fun ChannelLogoAvatar(
    logoUrl: String?,
    channelName: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .size(52.dp)
            .clip(RoundedCornerShape(14.dp)),
        color = AppleTvGlassElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AppleTvHairline)
    ) {
        if (!logoUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = logoUrl,
                contentDescription = "$channelName logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                loading = { ChannelLogoFallback(channelName) },
                error = { ChannelLogoFallback(channelName) }
            )
        } else {
            ChannelLogoFallback(channelName)
        }
    }
}

@Composable
fun ChannelLogoFallback(channelName: String) {
    val initials = channelName.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "TV" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(AppleTvGlassElevated, AppleTvCharcoal)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (initials.length <= 2) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = AppleTvTextPrimary,
                fontWeight = FontWeight.Bold
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Tv,
                contentDescription = null,
                tint = AppleTvTextPrimary
            )
        }
    }
}

@Composable
fun AppleTvChannelTile(
    channelId: String,
    name: String,
    logoUrl: String?,
    groupTitle: String,
    isPlaying: Boolean,
    isFavourite: Boolean,
    isYoutubeOnly: Boolean,
    onClick: () -> Unit,
    onToggleFavourite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "channelTileScale"
    )

    Column(
        modifier = modifier
            .zIndex(if (isFocused) 1f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("channel_row_$channelId")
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
                    isPlaying -> 2.dp
                    else -> 1.dp
                },
                color = when {
                    isFocused -> AppleTvFocusWhite
                    isPlaying -> AppleTvBlue
                    else -> AppleTvHairline
                }
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                AppleTvGlassElevated.copy(alpha = 0.65f),
                                AppleTvCharcoal,
                                AppleTvBlack
                            )
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!logoUrl.isNullOrBlank()) {
                        SubcomposeAsyncImage(
                            model = logoUrl,
                            contentDescription = "$name logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                            loading = { ChannelLogoFallback(name) },
                            error = { ChannelLogoFallback(name) }
                        )
                    } else {
                        ChannelLogoFallback(name)
                    }
                }

                // Top-left status & YouTube-only badge
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isPlaying) {
                        Surface(
                            color = AppleTvFocusWhite,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = AppleTvFocusBlack,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "NOW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppleTvFocusBlack,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = AppleTvBlack.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.5.dp, AppleTvHairline)
                        ) {
                            Text(
                                text = groupTitle.ifBlank { "Live" },
                                style = MaterialTheme.typography.labelSmall,
                                color = AppleTvTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (isYoutubeOnly) {
                        Surface(
                            color = AppleTvRed.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("youtube_badge_$channelId")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SmartDisplay,
                                    contentDescription = "YouTube source",
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "YouTube",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFavourite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .minimumInteractiveComponentSize()
                        .background(AppleTvBlack.copy(alpha = 0.55f), CircleShape)
                        .testTag("favourite_toggle_$channelId")
                ) {
                    Icon(
                        imageVector = if (isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavourite) "Remove $name from favourites" else "Add $name to favourites",
                        tint = if (isFavourite) AppleTvRed else AppleTvTextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            color = if (isFocused) AppleTvFocusWhite else AppleTvTextPrimary,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (isYoutubeOnly) {
                "${groupTitle.ifBlank { "General" }} • YouTube"
            } else {
                groupTitle.ifBlank { "General" }
            },
            style = MaterialTheme.typography.bodySmall,
            color = AppleTvTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
