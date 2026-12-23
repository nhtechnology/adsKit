package com.test.compose.adslibrary.ui.nativead

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.test.compose.adslibrary.ui.common.DemoAdSlot
import com.test.compose.adslibrary.ui.common.DemoPrimaryButton
import com.test.compose.adslibrary.ui.common.DemoScreen
import io.monetize.kit.sdk.core.utils.adtype.NativeControllerConfig
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import io.monetize.kit.sdk.presentation.ui.native_ad.AdKitNativeAdView

@Composable
fun NativeAdsScreen(
    gotoFullScreenNative: () -> Unit
) {
    DemoScreen(
        title = "Native Ads",
        subtitle = "Four layouts rendered by AdKit",
        bottom = {
            DemoPrimaryButton(
                text = "Open full-screen native",
                onClick = gotoFullScreenNative,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(16.dp)
            )
        }
    ) {
        DemoAdSlot("Large", "large_native") {
            AdKitNativeAdView(
                nativeControllerConfig = NativeControllerConfig(
                    placementKey = "large_native",
                    adIdKey = "large_native"
                ),
                adCallBack = emptyAdCallback()
            )
        }

        DemoAdSlot("Small with media", "small_native_media_view") {
            AdKitNativeAdView(
                nativeControllerConfig = NativeControllerConfig(
                    placementKey = "small_native_media_view",
                    adIdKey = "small_native_media_view"
                ),
                adCallBack = emptyAdCallback()
            )
        }

        DemoAdSlot("Small", "small_native") {
            AdKitNativeAdView(
                nativeControllerConfig = NativeControllerConfig(
                    placementKey = "small_native",
                    adIdKey = "small_native"
                ),
                adCallBack = emptyAdCallback()
            )
        }

        DemoAdSlot("Small mini", "small_native_mini") {
            AdKitNativeAdView(
                nativeControllerConfig = NativeControllerConfig(
                    placementKey = "small_native_mini",
                    adIdKey = "small_native_mini"
                ),
                adCallBack = emptyAdCallback()
            )
        }
    }
}

fun emptyAdCallback() = object : AdCallBack {
    override fun onAdFailed(reason: String) {
        Log.d("AdFailed", "onAdFailed: $reason")
    }
    override fun onAdShow() {}
    override fun onAdClick() {}
}
