package com.test.compose.adslibrary.ui.premium

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.test.compose.adslibrary.ui.common.DemoCard
import com.test.compose.adslibrary.ui.common.DemoColors
import com.test.compose.adslibrary.ui.common.DemoPrimaryButton
import com.test.compose.adslibrary.ui.common.DemoScreen
import com.test.compose.adslibrary.ui.common.DemoSectionTitle
import com.test.compose.adslibrary.ui.nativead.emptyAdCallback
import io.monetize.kit.sdk.core.utils.adtype.BannerControllerConfig
import io.monetize.kit.sdk.core.utils.adtype.NativeControllerConfig
import io.monetize.kit.sdk.presentation.ui.banner.AdKitBannerAdView
import io.monetize.kit.sdk.presentation.ui.native_ad.AdKitNativeAdView

@Composable
fun SubscriptionScreen() {

    val factory = remember { SubscriptionViewModelFactory() }
    val subscriptionViewModel: SubscriptionViewModel = viewModel(factory = factory)

    val activity = LocalActivity.current as Activity
    val state by subscriptionViewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        subscriptionViewModel.loadProducts(activity)
    }

    DemoScreen(
        title = "Premium",
        subtitle = "Remove ads and unlock features",
        bottom = {
            AdKitBannerAdView(
                bannerControllerConfig = BannerControllerConfig(
                    placementKey = "premium_banner",
                    adIdKey = "banner_common"
                ),
                adCallBack = emptyAdCallback()
            )
        }
    ) {
        DemoSectionTitle("Subscription plans")

        SubscriptionOption(
            emoji = "🚫",
            title = "Remove Ads",
            price = state.removeAdsPrice,
            isSelected = state.selectedButtonPos == 0,
            onClick = { subscriptionViewModel.updateSelectedButtonPos(0) }
        )
        Spacer(Modifier.height(10.dp))
        SubscriptionOption(
            emoji = "⭐",
            title = "Feature 1",
            price = state.feature1Price,
            isSelected = state.selectedButtonPos == 1,
            onClick = { subscriptionViewModel.updateSelectedButtonPos(1) }
        )
        Spacer(Modifier.height(10.dp))
        SubscriptionOption(
            emoji = "💫",
            title = "Feature 2",
            price = state.feature2Price,
            isSelected = state.selectedButtonPos == 2,
            onClick = { subscriptionViewModel.updateSelectedButtonPos(2) }
        )
        Spacer(Modifier.height(10.dp))
        SubscriptionOption(
            emoji = "✨",
            title = "Feature 3",
            price = state.feature3Price,
            isSelected = state.selectedButtonPos == 3,
            onClick = { subscriptionViewModel.updateSelectedButtonPos(3) }
        )

        Spacer(Modifier.height(16.dp))
        DemoPrimaryButton(
            text = state.buttonText,
            modifier = Modifier.fillMaxWidth(),
            onClick = { subscriptionViewModel.purchase(activity) }
        )

        Spacer(Modifier.height(28.dp))
        DemoSectionTitle("Lifetime")

        DemoCard {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text("👑", fontSize = 30.sp)
                Spacer(Modifier.height(6.dp))
                Text("One-time purchase", fontSize = 13.sp, color = DemoColors.Muted)
                Text(
                    text = displayPrice(state.oneTimePrice),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = DemoColors.Ink
                )
                Spacer(Modifier.height(16.dp))
                DemoPrimaryButton(
                    text = state.buttonTextLifeTime,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { subscriptionViewModel.purchaseProduct(activity) }
                )
            }
        }

        Spacer(Modifier.height(28.dp))
        DemoSectionTitle("Sponsored")

        AdKitNativeAdView(
            nativeControllerConfig = NativeControllerConfig(
                placementKey = "subscription_native",
                adIdKey = "native_common"
            ),
            adCallBack = emptyAdCallback()
        )
    }
}

@Composable
fun SubscriptionOption(
    emoji: String,
    title: String,
    price: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFF1F0FF) else Color.White
        ),
        border = if (isSelected) BorderStroke(2.dp, DemoColors.Indigo) else BorderStroke(1.dp, DemoColors.Line),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 2.dp else 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Radio indicator
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(2.dp, if (isSelected) DemoColors.Indigo else DemoColors.Muted.copy(alpha = 0.4f), CircleShape)
            ) {
                if (isSelected) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(DemoColors.Indigo)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Text(emoji, fontSize = 18.sp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) DemoColors.Indigo else DemoColors.Ink,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = displayPrice(price),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = DemoColors.IndigoDark
            )
        }
    }
}

// Prices are empty or "null" until the store returns the products
private fun displayPrice(price: String?): String =
    price?.takeUnless { it.isBlank() || it == "null" } ?: "—"
