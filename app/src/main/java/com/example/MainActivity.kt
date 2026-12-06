package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ads.AdBannerBar
import com.example.ui.components.AppleTvTopNavBar
import com.example.ui.components.FullscreenVideoPlayer
import com.example.ui.navigation.ChannelsRoute
import com.example.ui.navigation.CountriesRoute
import com.example.ui.navigation.FavouritesRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.TopLevelDestination
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.CountriesScreen
import com.example.ui.screens.FavouritesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AppleTvBlack
import com.example.ui.theme.AppleTvFocusWhite
import com.example.ui.theme.StreamVaultTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.StartupRouteTarget
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        viewModel.initializeAdsAndConsent(this)

        setContent {
            StreamVaultTheme {
                StreamVaultApp(viewModel = viewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.playerController.pauseIfPlaying()
    }
}

@Composable
fun StreamVaultApp(viewModel: MainViewModel) {
    val startupTarget by viewModel.startupTarget.collectAsStateWithLifecycle()
    val countriesState by viewModel.countriesUiState.collectAsStateWithLifecycle()
    val channelsState by viewModel.channelsUiState.collectAsStateWithLifecycle()
    val favouritesState by viewModel.favouritesUiState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsUiState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val favouriteIds by viewModel.favouriteIds.collectAsStateWithLifecycle()

    if (startupTarget == StartupRouteTarget.PENDING) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppleTvBlack),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = AppleTvFocusWhite)
        }
        return
    }

    val startDestination: Any = remember(startupTarget) {
        when (startupTarget) {
            StartupRouteTarget.FAVOURITES -> FavouritesRoute
            StartupRouteTarget.CHANNELS -> ChannelsRoute
            StartupRouteTarget.COUNTRIES, StartupRouteTarget.PENDING -> CountriesRoute
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(settingsState.feedbackMessage) {
        val msg = settingsState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSettingsFeedback()
        }
    }

    val activeTab = when {
        currentDestination?.hasRoute<ChannelsRoute>() == true -> TopLevelDestination.CHANNELS
        currentDestination?.hasRoute<FavouritesRoute>() == true -> TopLevelDestination.FAVOURITES
        currentDestination?.hasRoute<SettingsRoute>() == true -> TopLevelDestination.SETTINGS
        else -> TopLevelDestination.COUNTRIES
    }

    val showBannerAd = !playerState.isFullscreen && currentDestination != null && (
        currentDestination.hasRoute<CountriesRoute>() ||
            currentDestination.hasRoute<ChannelsRoute>() ||
            currentDestination.hasRoute<FavouritesRoute>()
        )

    fun navigateToTab(dest: TopLevelDestination) {
        val route: Any = when (dest) {
            TopLevelDestination.COUNTRIES -> CountriesRoute
            TopLevelDestination.CHANNELS -> ChannelsRoute
            TopLevelDestination.FAVOURITES -> FavouritesRoute
            TopLevelDestination.SETTINGS -> SettingsRoute
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppleTvBlack)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = AppleTvBlack,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (!playerState.isFullscreen) {
                    AppleTvTopNavBar(
                        currentDestination = activeTab,
                        isPickingRandom = countriesState.isPickingRandom,
                        onSelectDestination = ::navigateToTab,
                        onRandomClick = {
                            viewModel.playRandomChannel {
                                navigateToTab(TopLevelDestination.CHANNELS)
                            }
                        },
                        modifier = Modifier.statusBarsPadding()
                    )
                }
            },
            bottomBar = {
                if (showBannerAd) {
                    AdBannerBar(
                        canRequestAds = settingsState.consentUiState.canRequestAds,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    )
                } else if (!playerState.isFullscreen) {
                    Box(modifier = Modifier.navigationBarsPadding())
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable<CountriesRoute> {
                    CountriesScreen(
                        uiState = countriesState,
                        lastCountryCode = settingsState.lastCountryCode,
                        onSearchChanged = viewModel::onCountrySearchChanged,
                        onRegionSelected = viewModel::onRegionSelected,
                        onCountryClick = { country ->
                            viewModel.selectCountry(country) {
                                navigateToTab(TopLevelDestination.CHANNELS)
                            }
                        },
                        onRandomChannelClick = {
                            viewModel.playRandomChannel {
                                navigateToTab(TopLevelDestination.CHANNELS)
                            }
                        },
                        onRefreshClick = { viewModel.refreshCountries(forceRefresh = true) }
                    )
                }

                composable<ChannelsRoute> {
                    ChannelsScreen(
                        uiState = channelsState,
                        playerState = playerState,
                        exoPlayer = viewModel.playerController.exoPlayer,
                        playerController = viewModel.playerController,
                        favouriteIds = favouriteIds,
                        onSearchChanged = viewModel::onChannelSearchChanged,
                        onCategorySelected = viewModel::onCategorySelected,
                        onChannelClick = viewModel::playChannelFromCountryList,
                        onToggleFavourite = viewModel::toggleFavourite,
                        onRefreshChannels = viewModel::refreshCurrentCountryChannels,
                        onSwitchCountryClick = { navigateToTab(TopLevelDestination.COUNTRIES) },
                        onPlayPause = viewModel.playerController::togglePlayPause,
                        onNext = { viewModel.playerController.playNext(countAsChannelChange = true) },
                        onPrevious = viewModel.playerController::playPrevious,
                        onRetryPlayer = viewModel.playerController::retry,
                        onToggleFullscreen = viewModel.playerController::toggleFullscreen,
                        onClosePlayer = viewModel.playerController::closePlayer
                    )
                }

                composable<FavouritesRoute> {
                    FavouritesScreen(
                        uiState = favouritesState,
                        playerState = playerState,
                        exoPlayer = viewModel.playerController.exoPlayer,
                        playerController = viewModel.playerController,
                        favouriteIds = favouriteIds,
                        onPlayLastWatched = viewModel::playLastWatched,
                        onPlayFavourite = viewModel::playFavourite,
                        onRemoveFavourite = { removed ->
                            viewModel.removeFavourite(removed)
                            coroutineScope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Removed ${removed.channelName}",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.restoreFavourite(removed)
                                }
                            }
                        },
                        onReorderGroup = viewModel::reorderFavouritesInGroup,
                        onBrowseCountries = { navigateToTab(TopLevelDestination.COUNTRIES) },
                        onToggleCurrentFavourite = viewModel::toggleFavourite,
                        onPlayPause = viewModel.playerController::togglePlayPause,
                        onNext = { viewModel.playerController.playNext(countAsChannelChange = true) },
                        onPrevious = viewModel.playerController::playPrevious,
                        onRetryPlayer = viewModel.playerController::retry,
                        onToggleFullscreen = viewModel.playerController::toggleFullscreen,
                        onClosePlayer = viewModel.playerController::closePlayer
                    )
                }

                composable<SettingsRoute> {
                    SettingsScreen(
                        uiState = settingsState,
                        onSelectLaunchDestination = viewModel::setLaunchDestination,
                        onToggleIptvOrg = viewModel::setIptvOrgEnabled,
                        onToggleFamelack = viewModel::setFamelackEnabled,
                        onRefreshChannels = viewModel::refreshChannelsFromSettings,
                        onRefreshCountriesCache = { viewModel.refreshCountries(forceRefresh = true) },
                        onOpenUmpConsentForm = viewModel::openUmpConsentForm
                    )
                }
            }
        }

        // Fullscreen landscape cinema player overlays everything (hides top nav & banner ads)
        if (playerState.isFullscreen && playerState.currentChannel != null) {
            FullscreenVideoPlayer(
                playerState = playerState,
                exoPlayer = viewModel.playerController.exoPlayer,
                playerController = viewModel.playerController,
                onPlayPause = viewModel.playerController::togglePlayPause,
                onNext = { viewModel.playerController.playNext(countAsChannelChange = true) },
                onPrevious = viewModel.playerController::playPrevious,
                onRetry = viewModel.playerController::retry,
                onExitFullscreen = { viewModel.playerController.setFullscreen(false) }
            )
        }
    }
}
