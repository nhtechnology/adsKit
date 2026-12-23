package com.test.compose.adslibrary.ui.banner

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.test.compose.adslibrary.ui.common.DemoAdSlot
import com.test.compose.adslibrary.ui.common.DemoCard
import com.test.compose.adslibrary.ui.common.DemoColors
import com.test.compose.adslibrary.ui.common.DemoScreen
import com.test.compose.adslibrary.ui.nativead.emptyAdCallback
import io.monetize.kit.sdk.core.utils.adtype.BannerControllerConfig
import io.monetize.kit.sdk.presentation.ui.banner.AdKitBannerAdView

@Composable
fun BannerScreen() {
    DemoScreen(
        title = "Banner Ads",
        subtitle = "Adaptive, collapsible and fixed sizes",
        // Collapsible banners stay pinned above and below the list
        top = {
            AdKitBannerAdView(
                bannerControllerConfig = BannerControllerConfig(
                    placementKey = "top_banner_collapsable",
                    adIdKey = "top_banner_collapsable"
                ),
                adCallBack = emptyAdCallback()
            )
        },
        bottom = {
            AdKitBannerAdView(
                bannerControllerConfig = BannerControllerConfig(
                    placementKey = "bottom_banner_collapsable",
                    adIdKey = "bottom_banner_collapsable"
                ),
                adCallBack = emptyAdCallback()
            )
        }
    ) {
        DemoCard(Modifier.padding(bottom = 24.dp)) {
            Text(
                text = "The collapsible banners are pinned to the top and bottom of this screen. " +
                        "Scroll the list to see the other banner sizes.",
                fontSize = 13.sp,
                color = DemoColors.Muted,
                lineHeight = 18.sp,
                modifier = Modifier.padding(14.dp)
            )
        }

        DemoAdSlot("Adaptive", "adaptive_banner") {
            AdKitBannerAdView(
                bannerControllerConfig = BannerControllerConfig(
                    placementKey = "adaptive_banner",
                    adIdKey = "adaptive_banner"
                ),
                adCallBack = emptyAdCallback()
            )
        }

        DemoAdSlot("Large", "large_banner") {
            AdKitBannerAdView(
                bannerControllerConfig = BannerControllerConfig(
                    placementKey = "large_banner",
                    adIdKey = "large_banner"
                ),
                adCallBack = emptyAdCallback()
            )
        }

        DemoAdSlot("Medium rectangle", "med_rec_banner") {
            AdKitBannerAdView(
                bannerControllerConfig = BannerControllerConfig(
                    placementKey = "med_rec_banner",
                    adIdKey = "med_rec_banner"
                ),
                adCallBack = emptyAdCallback()
            )
        }

        DemoAdSlot("Large anchored", "large_anchored_banner") {
            AdKitBannerAdView(
                bannerControllerConfig = BannerControllerConfig(
                    placementKey = "large_anchored_banner",
                    adIdKey = "large_anchored_banner"
                ),
                adCallBack = emptyAdCallback()
            )
        }
    }
}
