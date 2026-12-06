package com.example.player

import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.ads.AdManager
import com.example.data.local.ChannelEntity
import com.example.data.repository.StreamVaultRepository
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface PlaybackSource {
    data class Hls(val url: String) : PlaybackSource
    data class YouTube(
        val videoId: String?,
        val channelId: String?,
        val pageUrl: String
    ) : PlaybackSource
}

data class PlayerUiState(
    val currentChannel: ChannelEntity? = null,
    val countryName: String = "",
    val countryFlag: String = "",
    val playlist: List<ChannelEntity> = emptyList(),
    val sources: List<PlaybackSource> = emptyList(),
    val activeSourceIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isOfflineError: Boolean = false,
    val isYouTubePaidOrBlocked: Boolean = false,
    val youtubeOpenUrl: String? = null,
    val errorMessage: String? = null,
    val isFullscreen: Boolean = false,
    val consecutiveErrors: Int = 0
) {
    val activeSource: PlaybackSource?
        get() = sources.getOrNull(activeSourceIndex)
}

@OptIn(UnstableApi::class)
class StreamPlayerController(
    private val appContext: Context,
    private val repository: StreamVaultRepository,
    private val adManager: AdManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var autoSkipJob: Job? = null
    private var activityProvider: (() -> Activity?) = { null }
    private var activeYouTubePlayer: YouTubePlayer? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    val exoPlayer: ExoPlayer by lazy {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(15_000)
            .setUserAgent("StreamVaultLive/1.0")

        ExoPlayer.Builder(appContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .build()
            .apply {
                addListener(playerListener)
            }
    }

    fun attachActivityProvider(provider: () -> Activity?) {
        activityProvider = provider
    }

    fun attachYouTubePlayer(player: YouTubePlayer?) {
        activeYouTubePlayer = player
    }

    fun detachYouTubePlayer(player: YouTubePlayer?) {
        if (activeYouTubePlayer === player) {
            activeYouTubePlayer = null
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (_state.value.activeSource is PlaybackSource.Hls) {
                _state.update { it.copy(isPlaying = isPlaying) }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (_state.value.activeSource !is PlaybackSource.Hls) return
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    _state.update { it.copy(isBuffering = true) }
                }
                Player.STATE_READY -> {
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isOfflineError = false,
                            isYouTubePaidOrBlocked = false,
                            errorMessage = null,
                            consecutiveErrors = 0
                        )
                    }
                }
                Player.STATE_ENDED, Player.STATE_IDLE -> {
                    _state.update { it.copy(isBuffering = false) }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val current = _state.value
            if (current.activeSource !is PlaybackSource.Hls) return

            val nextSourceIdx = current.activeSourceIndex + 1
            if (nextSourceIdx < current.sources.size) {
                val nextSource = current.sources[nextSourceIdx]
                if (nextSource is PlaybackSource.YouTube) {
                    Toast.makeText(
                        appContext,
                        "HLS unavailable — falling back to YouTube",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                activateSource(nextSourceIdx)
                return
            }

            handleChannelAllSourcesFailed()
        }
    }

    fun onYouTubeStateChanged(ytState: PlayerConstants.PlayerState) {
        if (_state.value.activeSource !is PlaybackSource.YouTube) return
        when (ytState) {
            PlayerConstants.PlayerState.PLAYING -> {
                _state.update {
                    it.copy(
                        isPlaying = true,
                        isBuffering = false,
                        isOfflineError = false,
                        isYouTubePaidOrBlocked = false,
                        errorMessage = null,
                        consecutiveErrors = 0
                    )
                }
            }
            PlayerConstants.PlayerState.BUFFERING -> {
                _state.update { it.copy(isBuffering = true) }
            }
            PlayerConstants.PlayerState.PAUSED,
            PlayerConstants.PlayerState.ENDED -> {
                _state.update { it.copy(isPlaying = false, isBuffering = false) }
            }
            else -> Unit
        }
    }

    fun onYouTubeError(error: PlayerConstants.PlayerError?) {
        val current = _state.value
        val ytSource = current.activeSource as? PlaybackSource.YouTube ?: return

        val nextSourceIdx = current.activeSourceIndex + 1
        if (nextSourceIdx < current.sources.size) {
            activateSource(nextSourceIdx)
            return
        }

        // Show "Not free on YouTube" + "Open in YouTube" for blocked, members-only, paid, or unembeddable streams
        _state.update {
            it.copy(
                isBuffering = false,
                isPlaying = false,
                isOfflineError = true,
                isYouTubePaidOrBlocked = true,
                youtubeOpenUrl = ytSource.pageUrl,
                errorMessage = "Not free on YouTube"
            )
        }
    }

    private fun handleChannelAllSourcesFailed() {
        val current = _state.value
        val nextConsecutive = current.consecutiveErrors + 1
        val canAutoSkip = current.playlist.size > 1 &&
            nextConsecutive < minOf(current.playlist.size, 5)

        _state.update {
            it.copy(
                isBuffering = false,
                isPlaying = false,
                isOfflineError = true,
                isYouTubePaidOrBlocked = false,
                errorMessage = "Stream offline",
                consecutiveErrors = nextConsecutive
            )
        }

        if (canAutoSkip) {
            Toast.makeText(
                appContext,
                "Stream offline — skipping to next channel",
                Toast.LENGTH_SHORT
            ).show()
            autoSkipJob?.cancel()
            autoSkipJob = scope.launch {
                delay(1_200L)
                playNext(countAsChannelChange = false)
            }
        } else if (current.playlist.size > 1) {
            Toast.makeText(
                appContext,
                "Stream offline — multiple streams unavailable",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun playChannel(
        channel: ChannelEntity,
        countryName: String,
        countryFlag: String,
        playlist: List<ChannelEntity>,
        countAsChannelChange: Boolean = true
    ) {
        autoSkipJob?.cancel()
        val effectivePlaylist = if (playlist.any { it.id == channel.id }) {
            playlist
        } else {
            listOf(channel) + playlist
        }

        val orderedSources = buildSourcesForChannel(channel)

        _state.update {
            it.copy(
                currentChannel = channel,
                countryName = countryName,
                countryFlag = countryFlag,
                playlist = effectivePlaylist,
                sources = orderedSources,
                activeSourceIndex = 0,
                isBuffering = true,
                isOfflineError = false,
                isYouTubePaidOrBlocked = false,
                youtubeOpenUrl = channel.effectiveYoutubePageUrl(),
                errorMessage = null,
                consecutiveErrors = if (countAsChannelChange) 0 else it.consecutiveErrors
            )
        }

        scope.launch {
            repository.saveLastWatched(channel, countryName, countryFlag)
        }

        if (countAsChannelChange) {
            adManager.recordChannelChangeAndMaybeShowAd(
                activity = activityProvider(),
                onBeforeAdShow = { pauseIfPlaying() },
                onAfterAdDismiss = {
                    val cur = _state.value
                    if (cur.currentChannel != null && !cur.isOfflineError) {
                        when (cur.activeSource) {
                            is PlaybackSource.Hls -> exoPlayer.play()
                            is PlaybackSource.YouTube -> activeYouTubePlayer?.play()
                            null -> Unit
                        }
                    }
                }
            )
        }

        if (orderedSources.isEmpty()) {
            handleChannelAllSourcesFailed()
        } else {
            activateSource(0)
        }
    }

    private fun buildSourcesForChannel(channel: ChannelEntity): List<PlaybackSource> {
        val list = mutableListOf<PlaybackSource>()
        // Prefer HLS streams first
        channel.allHlsUrls().forEach { url ->
            list.add(PlaybackSource.Hls(url))
        }
        // Keep YouTube as fallback (or primary if YouTube-only)
        if (channel.hasYoutube) {
            val pageUrl = channel.effectiveYoutubePageUrl()
            if (pageUrl != null) {
                list.add(
                    PlaybackSource.YouTube(
                        videoId = channel.youtubeVideoId,
                        channelId = channel.youtubeChannelId,
                        pageUrl = pageUrl
                    )
                )
            }
        }
        return list
    }

    private fun activateSource(index: Int) {
        val sources = _state.value.sources
        val source = sources.getOrNull(index) ?: return

        _state.update {
            it.copy(
                activeSourceIndex = index,
                isBuffering = true,
                isOfflineError = false,
                isYouTubePaidOrBlocked = false,
                errorMessage = null
            )
        }

        when (source) {
            is PlaybackSource.Hls -> {
                activeYouTubePlayer?.pause()
                startHlsPlayback(source.url)
            }
            is PlaybackSource.YouTube -> {
                exoPlayer.stop()
                if (source.videoId.isNullOrBlank()) {
                    // YouTube channel/handle URL without an embeddable videoId; provide Open in YouTube
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            isOfflineError = true,
                            isYouTubePaidOrBlocked = true,
                            youtubeOpenUrl = source.pageUrl,
                            errorMessage = "YouTube channel stream — tap Open in YouTube"
                        )
                    }
                }
            }
        }
    }

    private fun startHlsPlayback(streamUrl: String) {
        runCatching {
            exoPlayer.stop()
            exoPlayer.setMediaItem(MediaItem.fromUri(streamUrl))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }.onFailure {
            val nextIdx = _state.value.activeSourceIndex + 1
            if (nextIdx < _state.value.sources.size) {
                activateSource(nextIdx)
            } else {
                handleChannelAllSourcesFailed()
            }
        }
    }

    fun retry() {
        autoSkipJob?.cancel()
        if (_state.value.currentChannel == null || _state.value.sources.isEmpty()) return
        _state.update {
            it.copy(
                consecutiveErrors = 0,
                isOfflineError = false,
                isYouTubePaidOrBlocked = false,
                errorMessage = null
            )
        }
        activateSource(0)
    }

    fun playNext(countAsChannelChange: Boolean = true) {
        val current = _state.value
        val active = current.currentChannel ?: return
        val list = current.playlist
        if (list.isEmpty()) return
        val index = list.indexOfFirst { it.id == active.id }
        val nextIndex = if (index < 0 || index >= list.lastIndex) 0 else index + 1
        playChannel(
            channel = list[nextIndex],
            countryName = current.countryName,
            countryFlag = current.countryFlag,
            playlist = list,
            countAsChannelChange = countAsChannelChange
        )
    }

    fun playPrevious() {
        val current = _state.value
        val active = current.currentChannel ?: return
        val list = current.playlist
        if (list.isEmpty()) return
        val index = list.indexOfFirst { it.id == active.id }
        val prevIndex = if (index <= 0) list.lastIndex else index - 1
        playChannel(
            channel = list[prevIndex],
            countryName = current.countryName,
            countryFlag = current.countryFlag,
            playlist = list,
            countAsChannelChange = true
        )
    }

    fun togglePlayPause() {
        val current = _state.value
        if (current.isOfflineError) {
            retry()
            return
        }
        when (current.activeSource) {
            is PlaybackSource.Hls -> {
                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
            }
            is PlaybackSource.YouTube -> {
                if (current.isPlaying) activeYouTubePlayer?.pause() else activeYouTubePlayer?.play()
            }
            null -> Unit
        }
    }

    fun toggleFullscreen() {
        _state.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    fun setFullscreen(fullscreen: Boolean) {
        _state.update { it.copy(isFullscreen = fullscreen) }
    }

    fun closePlayer() {
        autoSkipJob?.cancel()
        exoPlayer.stop()
        activeYouTubePlayer?.pause()
        activeYouTubePlayer = null
        _state.update { PlayerUiState() }
    }

    fun pauseIfPlaying() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        }
        if (_state.value.activeSource is PlaybackSource.YouTube) {
            activeYouTubePlayer?.pause()
        }
    }

    fun release() {
        autoSkipJob?.cancel()
        exoPlayer.removeListener(playerListener)
        exoPlayer.release()
        activeYouTubePlayer = null
    }
}
