package com.test.compose.adslibrary.ui.squeezeback

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.test.compose.adslibrary.ui.common.DemoArticleCard
import com.test.compose.adslibrary.ui.common.DemoCard
import com.test.compose.adslibrary.ui.common.DemoColors
import com.test.compose.adslibrary.ui.common.DemoPrimaryButton
import com.test.compose.adslibrary.ui.common.DemoScreen
import com.test.compose.adslibrary.ui.common.DemoSecondaryButton
import com.test.compose.adslibrary.ui.common.DemoSectionTitle
import com.test.compose.adslibrary.ui.common.DemoStatus
import io.monetize.kit.sdk.core.utils.adtype.SqueezebackAdConfig
import io.monetize.kit.sdk.core.utils.adtype.SqueezebackAdScope
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import io.monetize.kit.sdk.core.utils.init.AdKit
import io.monetize.kit.sdk.presentation.ui.squeezeback.AdKitSqueezebackAd

// Shown while the composable is on this screen; hidden when the user leaves it
private val screenSqueezebackConfig = SqueezebackAdConfig(placementKey = "squeezeback_ad", scope = SqueezebackAdScope.SCREEN)

// Stays while the user moves between screens, until Hide or the user closes it
private val appSqueezebackConfig = SqueezebackAdConfig(
    placementKey = "squeezeback_ad",
    fallbackBackgroundColor = 0xFF263238.toInt(),
    scope = SqueezebackAdScope.APPLICATION,
)

private val Blue = Color(0xFF2D9CDB)

@Composable
fun SqueezebackAdScreen() {
    val activity = LocalActivity.current as Activity
    var showOnThisScreen by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("No ad shown") }

    val adCallBack = remember {
        object : AdCallBack {
            override fun onAdFailed(reason: String) {
                showOnThisScreen = false
                status = "Failed: $reason"
            }

            override fun onAdShow() {
                status = "Ad shown (impression)"
            }

            override fun onAdClick() {
                status = "Ad clicked"
            }
        }
    }

    if (showOnThisScreen) {
        AdKitSqueezebackAd(
            squeezebackAdConfig = screenSqueezebackConfig,
            adCallBack = adCallBack,
            onAdHidden = {
                showOnThisScreen = false
                status = "Hidden"
            }
        )
    }

    DemoScreen(
        title = "Squeezeback",
        subtitle = "Shrinks your content and wraps an ad around it",
        scrollable = false
    ) {
        DemoCard {
            Column(Modifier.padding(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DemoPrimaryButton("This screen", Modifier.weight(1f)) {
                        status = "Loading..."
                        showOnThisScreen = true
                    }
                    DemoPrimaryButton("Whole app", Modifier.weight(1f)) {
                        showOnThisScreen = false
                        status = "Loading..."
                        AdKit.squeezebackAdHelper.show(activity, appSqueezebackConfig, adCallBack) { status = "Hidden" }
                    }
                }
                Spacer(Modifier.height(10.dp))
                DemoSecondaryButton("Hide", Modifier.fillMaxWidth()) {
                    showOnThisScreen = false
                    AdKit.squeezebackAdHelper.hide()
                    status = "Hidden"
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Portrait only. This screen: hidden when you leave. Whole app: stays across screens until hidden or closed.",
                    fontSize = 12.sp,
                    color = DemoColors.Muted,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(12.dp))
                DemoStatus(status)
            }
        }

        Spacer(Modifier.height(24.dp))
        DemoSectionTitle("Sample content")

        // Content that gets squeezed into a smaller view while the ad is shown
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items((1..30).toList()) { i ->
                DemoArticleCard(
                    title = "Article $i",
                    body = "A squeezeback ad shrinks the app content into a smaller view and shows a " +
                            "native ad around it, so the user can keep using the app.",
                    tint = Blue
                )
            }
        }
    }
}
