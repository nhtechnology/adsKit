package com.test.compose.adslibrary.ui.inter

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.test.compose.adslibrary.ui.common.DemoActionRow
import com.test.compose.adslibrary.ui.common.DemoCard
import com.test.compose.adslibrary.ui.common.DemoDivider
import com.test.compose.adslibrary.ui.common.DemoScreen
import com.test.compose.adslibrary.ui.common.DemoSectionTitle
import io.monetize.kit.sdk.ads.interstitial.InterstitialControllerListener
import io.monetize.kit.sdk.ads.rewarded.RewardedControllerListener
import io.monetize.kit.sdk.core.utils.init.AdKit

private val Orange = Color(0xFFF2994A)
private val Teal = Color(0xFF00A389)
private val Gold = Color(0xFFE2B93B)

@Composable
fun InterAdsScreen() {

    val activity = LocalActivity.current as Activity

    DemoScreen(
        title = "Interstitial & Rewarded",
        subtitle = "Full-screen ads shown on demand"
    ) {
        DemoSectionTitle("Interstitial · preloaded")
        DemoCard {
            DemoActionRow("⚡", "No counter", "inter_preload", Orange) {
                AdKit.interHelper.showInterAd(
                    activity = activity,
                    placementKey = "inter_preload",
                    adIdKey = "inter_common",
                    listener = emptyInterListener()
                )
            }
            DemoDivider()
            DemoActionRow("🔢", "Counter = 1", "inter_preload_with_counter", Orange) {
                AdKit.interHelper.showInterAd(
                    activity = activity,
                    placementKey = "inter_preload_with_counter",
                    adIdKey = "inter_common",
                    listener = emptyInterListener(),
                    "inter_pref_key",
                    1
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        DemoSectionTitle("Interstitial · instant")
        DemoCard {
            DemoActionRow("🚀", "No counter", "inter_instant", Teal) {
                AdKit.interHelper.showInterAd(
                    activity = activity,
                    placementKey = "inter_instant",
                    adIdKey = "inter_common",
                    listener = emptyInterListener()
                )
            }
            DemoDivider()
            DemoActionRow("🔢", "Counter = 1", "inter_instant_with_counter", Teal) {
                AdKit.interHelper.showInterAd(
                    activity = activity,
                    placementKey = "inter_instant_with_counter",
                    adIdKey = "inter_common",
                    listener = emptyInterListener(),
                    "inter_pref_key",
                    1
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        DemoSectionTitle("Rewarded")
        DemoCard {
            DemoActionRow("🎁", "Reward ad", "reward_ad · shows a toast with the result", Gold) {
                AdKit.rewardHelper.showRewardAd(
                    activity = activity,
                    placementKey = "reward_ad",
                    adIdKey = "reward_common",
                    listener = object : RewardedControllerListener {
                        override fun onRewardDismissed(
                            isRewarded: Boolean,
                            reason: String
                        ) {
                            Toast.makeText(
                                activity,
                                if (isRewarded) "Reward Granted" else "Reward Not Granted",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }
        }
    }
}

fun emptyInterListener() = object : InterstitialControllerListener {
    override fun onAdClosed(isInterShowed: Boolean, reason: String) {}
}
