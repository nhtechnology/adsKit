package com.test.compose.adslibrary.ui.pip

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
import io.monetize.kit.sdk.core.utils.adtype.PipAdConfig
import io.monetize.kit.sdk.core.utils.adtype.PipAdPosition
import io.monetize.kit.sdk.core.utils.adtype.PipAdScope
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import io.monetize.kit.sdk.core.utils.init.AdKit
import io.monetize.kit.sdk.presentation.ui.pip.AdKitPictureInPictureAd

// Shown while the composable is on this screen; hidden when the user leaves it
private val screenPipConfig = PipAdConfig(placementKey = "pip_ad", scope = PipAdScope.SCREEN,
    position = PipAdPosition.BOTTOM_RIGHT,)

// Stays while the user moves between screens, until Hide or the user closes it
private val appPipConfig = PipAdConfig(
    placementKey = "pip_ad",
    position = PipAdPosition.TOP_RIGHT,
    scope = PipAdScope.APPLICATION,
)

private val Purple = Color(0xFF9B51E0)

@Composable
fun PipAdScreen() {
    val activity = LocalActivity.current as Activity
    var showOnThisScreen by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("No ad shown") }

    val adCallBack = remember {
        object : AdCallBack {
            override fun onAdFailed(reason: String) {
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
        AdKitPictureInPictureAd(
            pipAdConfig = screenPipConfig,
            adCallBack = adCallBack,
            onAdHidden = {
                showOnThisScreen = false
                status = "Hidden"
            }
        )
    }

    DemoScreen(
        title = "Picture-in-Picture",
        subtitle = "A floating video ad over your content",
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
                        AdKit.pipAdHelper.show(activity, appPipConfig, adCallBack) { status = "Hidden" }
                    }
                }
                Spacer(Modifier.height(10.dp))
                DemoSecondaryButton("Hide", Modifier.fillMaxWidth()) {
                    showOnThisScreen = false
                    AdKit.pipAdHelper.hide()
                    status = "Hidden"
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "This screen: hidden when you leave. Whole app: stays across screens until hidden or closed.",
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

        // Content for the floating ad to sit on top of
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
                    body = "The picture-in-picture ad floats over content like articles, feeds or " +
                            "gameplay. The user can drag it to another corner or close it.",
                    tint = Purple
                )
            }
        }
    }
}
