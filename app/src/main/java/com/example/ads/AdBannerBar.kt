package com.example.ads

import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.AppleTvBlack
import com.example.ui.theme.AppleTvHairlineSubtle
import com.example.ui.theme.AppleTvTextMuted
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

@Composable
fun AdBannerBar(
    canRequestAds: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isPreview = LocalInspectionMode.current
    var adViewRef by remember { mutableStateOf<AdView?>(null) }
    var hasRequestedAd by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            adViewRef?.destroy()
            adViewRef = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(AppleTvBlack.copy(alpha = 0.94f))
            .border(width = 0.5.dp, color = AppleTvHairlineSubtle)
            .padding(vertical = 4.dp, horizontal = 16.dp)
            .heightIn(min = 50.dp)
            .testTag("ad_banner_bar"),
        contentAlignment = Alignment.Center
    ) {
        if (isPreview) {
            Text(
                text = if (AdMobConstants.isUsingLiveBanner) "AdMob Banner" else "AdMob Test Banner",
                style = MaterialTheme.typography.labelSmall,
                color = AppleTvTextMuted
            )
        } else if (canRequestAds) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp)),
                factory = { context ->
                    runCatching {
                        AdView(context).apply {
                            setAdSize(AdSize.BANNER)
                            adUnitId = AdMobConstants.bannerAdUnitId
                            adViewRef = this
                            hasRequestedAd = true
                            loadAd(AdRequest.Builder().build())
                        }
                    }.getOrElse {
                        FrameLayout(context)
                    }
                },
                update = { view ->
                    if (view is AdView && !hasRequestedAd) {
                        hasRequestedAd = true
                        view.loadAd(AdRequest.Builder().build())
                    }
                }
            )
        }
    }
}
