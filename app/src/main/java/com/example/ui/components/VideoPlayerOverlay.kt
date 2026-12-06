package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.player.PlaybackSource
import com.example.player.PlayerUiState
import com.example.player.StreamPlayerController
import com.example.ui.theme.AppleTvBlack
import com.example.ui.theme.AppleTvCharcoal
import com.example.ui.theme.AppleTvFocusBlack
import com.example.ui.theme.AppleTvFocusWhite
import com.example.ui.theme.AppleTvGlass
import com.example.ui.theme.AppleTvHairline
import com.example.ui.theme.AppleTvRed
import com.example.ui.theme.AppleTvTextPrimary
import com.example.ui.theme.AppleTvTextSecondary
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun InlineStreamPlayerCard(
    playerState: PlayerUiState,
    exoPlayer: ExoPlayer,
    playerController: StreamPlayerController,
    isFavourite: Boolean,
    onToggleFavourite: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onRetry: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val channel = playerState.currentChannel ?: return
    val activeSource = playerState.activeSource
    val isYouTube = activeSource is PlaybackSource.YouTube
    val context = LocalContext.current
    var showControls by remember(channel.id, isYouTube) { mutableStateOf(true) }

    LaunchedEffect(showControls, playerState.isPlaying, playerState.isOfflineError) {
        if (showControls && playerState.isPlaying && !playerState.isOfflineError) {
            delay(3500L)
            showControls = false
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, AppleTvHairline, RoundedCornerShape(22.dp))
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.key) {
                        Key.MediaPlayPause -> {
                            onPlayPause()
                            true
                        }
                        Key.ChannelUp, Key.MediaNext -> {
                            onNext()
                            true
                        }
                        Key.ChannelDown, Key.MediaPrevious -> {
                            onPrevious()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .testTag("inline_player_card"),
        color = AppleTvCharcoal,
        shape = RoundedCornerShape(22.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .aspectRatio(16f / 9f)
                    .background(AppleTvBlack)
                    .then(
                        if (!isYouTube) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { showControls = !showControls }
                        } else {
                            Modifier
                        }
                    )
            ) {
                when (activeSource) {
                    is PlaybackSource.YouTube -> {
                        if (!playerState.isFullscreen && !activeSource.videoId.isNullOrBlank() && !playerState.isOfflineError) {
                            YouTubeEmbedSurface(
                                videoId = activeSource.videoId,
                                playerController = playerController,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    is PlaybackSource.Hls, null -> {
                        ExoPlayerSurface(
                            exoPlayer = exoPlayer,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (playerState.isBuffering && !playerState.isOfflineError && !isYouTube) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AppleTvFocusWhite)
                    }
                }

                if (playerState.isOfflineError) {
                    OfflineStreamOverlay(
                        message = playerState.errorMessage ?: "Stream offline",
                        isYouTubePaidOrBlocked = playerState.isYouTubePaidOrBlocked,
                        youtubeOpenUrl = playerState.youtubeOpenUrl,
                        hasNext = playerState.playlist.size > 1,
                        onRetry = onRetry,
                        onNext = onNext,
                        onOpenInYouTube = { url -> openExternalYouTube(context, url) }
                    )
                }

                // For HLS, show custom Apple TV overlay controls; for YouTube, keep the official IFrame controls unobstructed
                if (!isYouTube) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showControls && !playerState.isOfflineError,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        PlayerControlsOverlay(
                            channelName = channel.name,
                            countryLabel = "${playerState.countryFlag} ${playerState.countryName}".trim(),
                            isPlaying = playerState.isPlaying,
                            isFullscreen = false,
                            hasPlaylist = playerState.playlist.size > 1,
                            onPlayPause = onPlayPause,
                            onPrevious = onPrevious,
                            onNext = onNext,
                            onToggleFullscreen = onToggleFullscreen,
                            onClose = onClose
                        )
                    }
                }
            }

            // Sleek Apple TV bottom info strip (never overlaps video surface)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppleTvGlass.copy(alpha = 0.92f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = when {
                        playerState.isOfflineError -> AppleTvGlass
                        isYouTube -> AppleTvRed.copy(alpha = 0.24f)
                        else -> AppleTvRed.copy(alpha = 0.22f)
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = when {
                            playerState.isOfflineError -> "OFFLINE"
                            isYouTube -> "YOUTUBE"
                            else -> "LIVE"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (playerState.isOfflineError) AppleTvTextSecondary else AppleTvRed,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = AppleTvTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${playerState.countryFlag} ${playerState.countryName} • ${channel.groupTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AppleTvTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (playerState.playlist.size > 1 && isYouTube) {
                    TvOverlayIconButton(
                        icon = Icons.Filled.SkipPrevious,
                        contentDescription = "Previous channel",
                        tint = AppleTvTextPrimary,
                        onClick = onPrevious
                    )
                    TvOverlayIconButton(
                        icon = Icons.Filled.SkipNext,
                        contentDescription = "Next channel",
                        tint = AppleTvTextPrimary,
                        onClick = onNext
                    )
                }
                TvOverlayIconButton(
                    icon = if (isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavourite) "Remove from favourites" else "Add to favourites",
                    tint = if (isFavourite) AppleTvRed else AppleTvTextPrimary,
                    onClick = onToggleFavourite,
                    modifier = Modifier.testTag("player_favourite_button")
                )
                Spacer(modifier = Modifier.width(4.dp))
                TvOverlayIconButton(
                    icon = Icons.Filled.Fullscreen,
                    contentDescription = "Enter fullscreen",
                    tint = AppleTvTextPrimary,
                    onClick = onToggleFullscreen,
                    modifier = Modifier.testTag("player_fullscreen_button")
                )
                TvOverlayIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "Close player",
                    tint = AppleTvTextSecondary,
                    onClick = onClose,
                    modifier = Modifier.testTag("player_close_button")
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun FullscreenVideoPlayer(
    playerState: PlayerUiState,
    exoPlayer: ExoPlayer,
    playerController: StreamPlayerController,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onRetry: () -> Unit,
    onExitFullscreen: () -> Unit
) {
    val channel = playerState.currentChannel ?: return
    val activeSource = playerState.activeSource
    val isYouTube = activeSource is PlaybackSource.YouTube
    val context = LocalContext.current
    val view = LocalView.current
    var showControls by remember { mutableStateOf(true) }

    BackHandler {
        onExitFullscreen()
    }

    DisposableEffect(context, view) {
        val activity = context.findActivity()
        val window = activity?.window
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            if (window != null) {
                WindowCompat.getInsetsController(window, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(showControls, playerState.isPlaying, playerState.isOfflineError) {
        if (showControls && playerState.isPlaying && !playerState.isOfflineError) {
            delay(3500L)
            showControls = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    showControls = true
                    when (keyEvent.key) {
                        Key.MediaPlayPause, Key.Spacebar -> {
                            onPlayPause()
                            true
                        }
                        Key.ChannelUp, Key.MediaNext -> {
                            onNext()
                            true
                        }
                        Key.ChannelDown, Key.MediaPrevious -> {
                            onPrevious()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .then(
                if (!isYouTube) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showControls = !showControls }
                } else {
                    Modifier
                }
            )
            .testTag("fullscreen_player")
    ) {
        when (activeSource) {
            is PlaybackSource.YouTube -> {
                if (!activeSource.videoId.isNullOrBlank() && !playerState.isOfflineError) {
                    YouTubeEmbedSurface(
                        videoId = activeSource.videoId,
                        playerController = playerController,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            is PlaybackSource.Hls, null -> {
                ExoPlayerSurface(
                    exoPlayer = exoPlayer,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (playerState.isBuffering && !playerState.isOfflineError && !isYouTube) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AppleTvFocusWhite)
            }
        }

        if (playerState.isOfflineError) {
            OfflineStreamOverlay(
                message = playerState.errorMessage ?: "Stream offline",
                isYouTubePaidOrBlocked = playerState.isYouTubePaidOrBlocked,
                youtubeOpenUrl = playerState.youtubeOpenUrl,
                hasNext = playerState.playlist.size > 1,
                onRetry = onRetry,
                onNext = onNext,
                onOpenInYouTube = { url -> openExternalYouTube(context, url) },
                onExitFullscreen = onExitFullscreen
            )
        }

        if (isYouTube && !playerState.isOfflineError) {
            // Minimal corner exit button so official YouTube IFrame controls stay unobstructed
            TvOverlayIconButton(
                icon = Icons.Filled.FullscreenExit,
                contentDescription = "Exit fullscreen",
                tint = AppleTvFocusWhite,
                onClick = onExitFullscreen,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    .testTag("player_overlay_fullscreen_button")
            )
        } else {
            androidx.compose.animation.AnimatedVisibility(
                visible = showControls && !playerState.isOfflineError,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                PlayerControlsOverlay(
                    channelName = channel.name,
                    countryLabel = "${playerState.countryFlag} ${playerState.countryName} • ${channel.groupTitle}",
                    isPlaying = playerState.isPlaying,
                    isFullscreen = true,
                    hasPlaylist = playerState.playlist.size > 1,
                    onPlayPause = onPlayPause,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onToggleFullscreen = onExitFullscreen,
                    onClose = onExitFullscreen,
                    modifier = Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding()
                )
            }
        }
    }
}

@Composable
private fun YouTubeEmbedSurface(
    videoId: String,
    playerController: StreamPlayerController,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var ytViewRef by remember { mutableStateOf<YouTubePlayerView?>(null) }
    var ytPlayerRef by remember { mutableStateOf<YouTubePlayer?>(null) }

    LaunchedEffect(videoId, ytPlayerRef) {
        ytPlayerRef?.loadVideo(videoId, 0f)
    }

    DisposableEffect(lifecycleOwner) {
        onDispose {
            ytViewRef?.let { view ->
                lifecycleOwner.lifecycle.removeObserver(view)
                view.release()
            }
            playerController.detachYouTubePlayer(ytPlayerRef)
        }
    }

    AndroidView(
        modifier = modifier.testTag("youtube_iframe_player"),
        factory = { ctx ->
            YouTubePlayerView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                lifecycleOwner.lifecycle.addObserver(this)
                ytViewRef = this
                addYouTubePlayerListener(object : AbstractYouTubePlayerListener() {
                    override fun onReady(youTubePlayer: YouTubePlayer) {
                        ytPlayerRef = youTubePlayer
                        playerController.attachYouTubePlayer(youTubePlayer)
                    }

                    override fun onStateChange(
                        youTubePlayer: YouTubePlayer,
                        state: PlayerConstants.PlayerState
                    ) {
                        playerController.onYouTubeStateChanged(state)
                    }

                    override fun onError(
                        youTubePlayer: YouTubePlayer,
                        error: PlayerConstants.PlayerError
                    ) {
                        playerController.onYouTubeError(error)
                    }
                })
            }
        }
    )
}

@OptIn(UnstableApi::class)
@Composable
private fun ExoPlayerSurface(
    exoPlayer: ExoPlayer,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            PlayerView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                keepScreenOn = true
                player = exoPlayer
            }
        },
        update = { view ->
            if (view.player !== exoPlayer) {
                view.player = exoPlayer
            }
        }
    )
}

@Composable
private fun PlayerControlsOverlay(
    channelName: String,
    countryLabel: String,
    isPlaying: Boolean,
    isFullscreen: Boolean,
    hasPlaylist: Boolean,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.78f),
                        Color.Black.copy(alpha = 0.22f),
                        Color.Black.copy(alpha = 0.84f)
                    )
                )
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channelName,
                    style = MaterialTheme.typography.titleLarge,
                    color = AppleTvFocusWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (countryLabel.isNotBlank()) {
                    Text(
                        text = countryLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppleTvTextPrimary.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!isFullscreen) {
                TvOverlayIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "Close player",
                    tint = AppleTvFocusWhite,
                    onClick = onClose
                )
            }
        }

        Surface(
            modifier = Modifier.align(Alignment.BottomCenter),
            color = AppleTvGlass.copy(alpha = 0.84f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, AppleTvHairline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(AppleTvRed, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppleTvFocusWhite,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (hasPlaylist) {
                    TvOverlayIconButton(
                        icon = Icons.Filled.SkipPrevious,
                        contentDescription = "Previous channel",
                        tint = AppleTvFocusWhite,
                        onClick = onPrevious,
                        modifier = Modifier.testTag("player_prev_button")
                    )
                }

                val playInteraction = remember { MutableInteractionSource() }
                val playFocused by playInteraction.collectIsFocusedAsState()
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .focusable(interactionSource = playInteraction)
                        .clickable(
                            interactionSource = playInteraction,
                            indication = null,
                            onClick = onPlayPause
                        )
                        .testTag("player_play_pause_button"),
                    color = AppleTvFocusWhite,
                    shape = CircleShape,
                    border = if (playFocused) BorderStroke(2.dp, AppleTvRed) else null
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = AppleTvFocusBlack,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                if (hasPlaylist) {
                    TvOverlayIconButton(
                        icon = Icons.Filled.SkipNext,
                        contentDescription = "Next channel",
                        tint = AppleTvFocusWhite,
                        onClick = onNext,
                        modifier = Modifier.testTag("player_next_button")
                    )
                }

                TvOverlayIconButton(
                    icon = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                    contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen",
                    tint = AppleTvFocusWhite,
                    onClick = onToggleFullscreen,
                    modifier = Modifier.testTag("player_overlay_fullscreen_button")
                )
            }
        }
    }
}

@Composable
private fun TvOverlayIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    IconButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .background(
                color = if (isFocused) AppleTvFocusWhite else Color.Transparent,
                shape = CircleShape
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isFocused) AppleTvFocusBlack else tint
        )
    }
}

@Composable
private fun OfflineStreamOverlay(
    message: String,
    isYouTubePaidOrBlocked: Boolean,
    youtubeOpenUrl: String?,
    hasNext: Boolean,
    onRetry: () -> Unit,
    onNext: () -> Unit,
    onOpenInYouTube: (String) -> Unit,
    onExitFullscreen: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.88f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        if (onExitFullscreen != null) {
            TvOverlayIconButton(
                icon = Icons.Filled.FullscreenExit,
                contentDescription = "Exit fullscreen",
                tint = AppleTvFocusWhite,
                onClick = onExitFullscreen,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isYouTubePaidOrBlocked) Icons.Filled.Lock else Icons.Filled.SignalWifiOff,
                contentDescription = message,
                tint = AppleTvRed,
                modifier = Modifier.size(38.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                color = AppleTvFocusWhite,
                modifier = Modifier.testTag("player_error_message")
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (isYouTubePaidOrBlocked && !youtubeOpenUrl.isNullOrBlank()) {
                    AppleTvPrimaryPillButton(
                        text = "Open in YouTube",
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        onClick = { onOpenInYouTube(youtubeOpenUrl) },
                        modifier = Modifier.testTag("open_in_youtube_button")
                    )
                } else {
                    AppleTvPrimaryPillButton(
                        text = "Retry",
                        icon = Icons.Filled.Refresh,
                        onClick = onRetry,
                        modifier = Modifier.testTag("player_retry_button")
                    )
                }

                if (hasNext) {
                    AppleTvGlassPillButton(
                        text = "Next",
                        icon = Icons.Filled.SkipNext,
                        onClick = onNext,
                        modifier = Modifier.testTag("player_skip_next_button")
                    )
                }
            }
        }
    }
}

private fun openExternalYouTube(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "No browser or YouTube app found", Toast.LENGTH_SHORT).show()
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
