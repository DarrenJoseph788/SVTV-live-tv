package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ads.AdMobConstants
import com.example.data.local.LaunchDestination
import com.example.ui.components.AppleTvGlassPillButton
import com.example.ui.components.AppleTvPrimaryPillButton
import com.example.ui.components.findActivity
import com.example.ui.theme.AppleTvAmber
import com.example.ui.theme.AppleTvBlue
import com.example.ui.theme.AppleTvCharcoal
import com.example.ui.theme.AppleTvFocusBlack
import com.example.ui.theme.AppleTvFocusWhite
import com.example.ui.theme.AppleTvGlass
import com.example.ui.theme.AppleTvGlassElevated
import com.example.ui.theme.AppleTvGreen
import com.example.ui.theme.AppleTvHairline
import com.example.ui.theme.AppleTvHairlineSubtle
import com.example.ui.theme.AppleTvTextMuted
import com.example.ui.theme.AppleTvTextPrimary
import com.example.ui.theme.AppleTvTextSecondary
import com.example.ui.viewmodel.SettingsUiState

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onSelectLaunchDestination: (LaunchDestination) -> Unit,
    onToggleIptvOrg: (Boolean) -> Unit,
    onToggleFamelack: (Boolean) -> Unit,
    onRefreshChannels: () -> Unit,
    onRefreshCountriesCache: () -> Unit,
    onOpenUmpConsentForm: (Activity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .padding(horizontal = 24.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = AppleTvFocusWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Data sources, launch preferences, offline cache, privacy & credits",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppleTvTextSecondary
                )
            }

            // Data sources toggles (iptv-org, Famelack) + Refresh channels button
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AppleTvGlass,
                    border = BorderStroke(1.dp, AppleTvHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CloudSync,
                                contentDescription = null,
                                tint = AppleTvFocusWhite,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Data sources",
                                style = MaterialTheme.typography.titleMedium,
                                color = AppleTvTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Merge community HLS playlists and YouTube-only channels per country.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppleTvTextSecondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        DataSourceToggleRow(
                            title = "iptv-org",
                            subtitle = "Community M3U playlists (HLS streams)",
                            checked = uiState.iptvOrgEnabled,
                            onCheckedChange = onToggleIptvOrg,
                            testTag = "toggle_source_iptv_org"
                        )

                        HorizontalDivider(
                            color = AppleTvHairlineSubtle,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )

                        DataSourceToggleRow(
                            title = "Famelack",
                            subtitle = "famelack-channels JSON (HLS + YouTube live)",
                            checked = uiState.famelackEnabled,
                            onCheckedChange = onToggleFamelack,
                            testTag = "toggle_source_famelack"
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        AppleTvPrimaryPillButton(
                            text = if (uiState.isRefreshingChannels) "Refreshing..." else "Refresh channels",
                            icon = Icons.Filled.Refresh,
                            isLoading = uiState.isRefreshingChannels,
                            onClick = onRefreshChannels,
                            modifier = Modifier.testTag("settings_refresh_channels_button")
                        )
                    }
                }
            }

            // Launch setting: "Open on: Countries / Favourites"
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AppleTvGlass,
                    border = BorderStroke(1.dp, AppleTvHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.RocketLaunch,
                                contentDescription = null,
                                tint = AppleTvFocusWhite,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Open on",
                                style = MaterialTheme.typography.titleMedium,
                                color = AppleTvTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Select the initial screen when StreamVault Live launches.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppleTvTextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppleTvLaunchOptionPill(
                                label = "Countries",
                                icon = Icons.Filled.Public,
                                selected = uiState.launchDestination == LaunchDestination.COUNTRIES,
                                onClick = { onSelectLaunchDestination(LaunchDestination.COUNTRIES) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("launch_option_countries")
                            )
                            AppleTvLaunchOptionPill(
                                label = "Favourites",
                                icon = Icons.Filled.Favorite,
                                selected = uiState.launchDestination == LaunchDestination.FAVOURITES,
                                onClick = { onSelectLaunchDestination(LaunchDestination.FAVOURITES) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("launch_option_favourites")
                            )
                        }
                    }
                }
            }

            // Offline Cache (Room)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AppleTvGlass,
                    border = BorderStroke(1.dp, AppleTvHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Cached,
                                    contentDescription = null,
                                    tint = AppleTvFocusWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Offline Cache (Room)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AppleTvTextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Cached countries: ${uiState.cachedCountriesCount} • Cached channels: ${uiState.cachedChannelsCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AppleTvBlue
                            )
                            if (uiState.lastCountryName != null || uiState.lastCountryCode != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Last country: ${uiState.lastCountryName ?: uiState.lastCountryCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AppleTvTextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        AppleTvGlassPillButton(
                            text = "Sync",
                            icon = Icons.Filled.Refresh,
                            onClick = onRefreshCountriesCache,
                            modifier = Modifier.testTag("settings_refresh_cache_button")
                        )
                    }
                }
            }

            // Google UMP Consent Form
            item {
                val interactionSource = remember { MutableInteractionSource() }
                val isFocused by interactionSource.collectIsFocusedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isFocused) 1.02f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "umpRowScale"
                )

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isFocused) AppleTvGlassElevated else AppleTvGlass,
                    border = BorderStroke(
                        width = if (isFocused) 2.dp else 1.dp,
                        color = if (isFocused) AppleTvFocusWhite else AppleTvHairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .focusable(interactionSource = interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            context.findActivity()?.let(onOpenUmpConsentForm)
                        }
                        .testTag("ump_consent_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PrivacyTip,
                            contentDescription = null,
                            tint = AppleTvFocusWhite,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Privacy & Ad Consent (UMP)",
                                style = MaterialTheme.typography.titleMedium,
                                color = AppleTvTextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = uiState.consentUiState.statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = AppleTvTextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Open Google UMP consent form",
                                style = MaterialTheme.typography.labelSmall,
                                color = AppleTvBlue
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = AppleTvTextMuted
                        )
                    }
                }
            }

            // AdMob Account Connection Status
            item {
                val isConnected = AdMobConstants.isFullyConnectedToAccount
                val accentColor = if (isConnected) AppleTvGreen else AppleTvAmber
                val statusTitle = when {
                    isConnected -> "AdMob Account Connected"
                    AdMobConstants.isPartiallyConnected -> "AdMob Partially Configured"
                    else -> "AdMob Using Test IDs"
                }
                val statusDescription = when {
                    isConnected -> "Serving ads from your connected Google AdMob account."
                    AdMobConstants.isPartiallyConnected -> "Some IDs still use Google test defaults. Set all three keys in the AI Studio Secrets panel:"
                    else -> "Add your AdMob IDs in the AI Studio Secrets panel to connect your account:"
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = accentColor.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("replace_test_ad_ids_note")
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isConnected) Icons.Filled.CheckCircle else Icons.Filled.AdsClick,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = statusTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = statusDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = AppleTvTextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = AppleTvCharcoal,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.5.dp, AppleTvHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "ADMOB_APP_ID: ${AdMobConstants.maskIdForDisplay(AdMobConstants.appId)} (${if (AdMobConstants.isUsingLiveAppId) "Live" else "Test"})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (AdMobConstants.isUsingLiveAppId) AppleTvGreen else AppleTvTextMuted
                                )
                                Text(
                                    text = "ADMOB_BANNER_AD_UNIT_ID: ${AdMobConstants.maskIdForDisplay(AdMobConstants.bannerAdUnitId)} (${if (AdMobConstants.isUsingLiveBanner) "Live" else "Test"})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (AdMobConstants.isUsingLiveBanner) AppleTvGreen else AppleTvTextMuted
                                )
                                Text(
                                    text = "ADMOB_INTERSTITIAL_AD_UNIT_ID: ${AdMobConstants.maskIdForDisplay(AdMobConstants.interstitialAdUnitId)} (${if (AdMobConstants.isUsingLiveInterstitial) "Live" else "Test"})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (AdMobConstants.isUsingLiveInterstitial) AppleTvGreen else AppleTvTextMuted
                                )
                            }
                        }
                    }
                }
            }

            // Credit footer for both iptv-org and Famelack
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AppleTvGlass,
                    border = BorderStroke(1.dp, AppleTvHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_credit_card")
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = AppleTvFocusWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "About & Credits",
                                style = MaterialTheme.typography.titleSmall,
                                color = AppleTvTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Channel lists from the iptv-org and Famelack (famelack-channels) communities. StreamVault Live does not host any video.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AppleTvTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DataSourceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = AppleTvTextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AppleTvTextSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AppleTvFocusBlack,
                checkedTrackColor = AppleTvFocusWhite,
                uncheckedThumbColor = AppleTvTextSecondary,
                uncheckedTrackColor = AppleTvCharcoal,
                uncheckedBorderColor = AppleTvHairline
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun AppleTvLaunchOptionPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "launchOptScale"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(50),
        color = when {
            selected -> AppleTvFocusWhite
            isFocused -> AppleTvGlassElevated
            else -> AppleTvCharcoal
        },
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = if (selected || isFocused) AppleTvFocusWhite else AppleTvHairline
        )
    ) {
        val fg = if (selected) AppleTvFocusBlack else AppleTvTextPrimary
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}
