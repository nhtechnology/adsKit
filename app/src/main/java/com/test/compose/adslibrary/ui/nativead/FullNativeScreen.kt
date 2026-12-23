package com.test.compose.adslibrary.ui.nativead

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.test.compose.adslibrary.ui.common.DemoScreen
import com.test.compose.adslibrary.ui.common.DemoSectionTitle
import io.monetize.kit.sdk.core.utils.adtype.NativeControllerConfig
import io.monetize.kit.sdk.presentation.ui.native_ad.AdKitNativeAdView

@Composable
fun FullNativeScreen() {
    // Not scrollable: the full native layout fills the height it is given
    // (media between the header and a bottom-pinned button), so it needs a bounded height
    DemoScreen(
        title = "Full-Screen Native",
        subtitle = "A native ad that fills the page",
        scrollable = false
    ) {
        DemoSectionTitle("full_native")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AdKitNativeAdView(
                nativeControllerConfig = NativeControllerConfig(
                    placementKey = "full_native",
                    adIdKey = "full_native"
                ),
                adCallBack = emptyAdCallback()
            )
        }
    }
}
