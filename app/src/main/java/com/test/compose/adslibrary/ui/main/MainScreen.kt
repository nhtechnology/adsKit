package com.test.compose.adslibrary.ui.main

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.test.compose.adslibrary.MainActivity
import com.test.compose.adslibrary.ui.common.DemoPrimaryButton
import com.test.compose.adslibrary.ui.common.DemoSecondaryButton
import com.test.compose.adslibrary.ui.nativead.emptyAdCallback
import com.test.compose.adslibrary.xml.MainXmlActivity
import io.monetize.kit.sdk.core.utils.adtype.BannerControllerConfig
import io.monetize.kit.sdk.core.utils.adtype.NativeControllerConfig
import io.monetize.kit.sdk.core.utils.init.AdKit
import io.monetize.kit.sdk.presentation.ui.banner.AdKitBannerAdView
import io.monetize.kit.sdk.presentation.ui.native_ad.AdKitNativeAdView

private val Indigo = Color(0xFF5B5FEF)
private val IndigoDark = Color(0xFF2E2F6E)
private val Ink = Color(0xFF1F2047)
private val Muted = Color(0xFF6B6F9A)

private data class AdFormat(
    val emoji: String,
    val title: String,
    val caption: String,
    val tint: Color,
    val onClick: () -> Unit,
)

@Composable
fun MainScreen(
    gotoBannerScreen: () -> Unit,
    gotoNativeAdsScreen: () -> Unit,
    gotoSubscription: () -> Unit,
    gotoMainScreen2: () -> Unit,
    gotoInterAds: () -> Unit,
    gotoSwipeableInter: () -> Unit,
    gotoPipAd: () -> Unit,
    gotoSqueezebackAd: () -> Unit,
) {

    val activity = LocalActivity.current as Activity
    var showExit by remember { mutableStateOf(false) }

    BackHandler { showExit = true }

    if (showExit) {
        ExitDialog(
            onDismissRequest = { showExit = false }
        )
    }

    val formats = listOf(
        AdFormat("📰", "Banner", "Adaptive & collapsible", Color(0xFF5B5FEF), gotoBannerScreen),
        AdFormat("🧩", "Native", "Custom layouts", Color(0xFF00A389), gotoNativeAdsScreen),
        AdFormat("🖼️", "Interstitial", "Full screen", Color(0xFFF2994A), gotoInterAds),
        AdFormat("👆", "Swipeable", "Paging feed", Color(0xFFEB5757), gotoSwipeableInter),
        AdFormat("📺", "Picture-in-Picture", "Floating window", Color(0xFF9B51E0), gotoPipAd),
        AdFormat("🗜️", "Squeezeback", "Shrinks content", Color(0xFF2D9CDB), gotoSqueezebackAd),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFF4F6FF), Color(0xFFE9ECFF))))
    ) {

        Header(
            onChangeLanguage = {
                AdKit.adKitPref.appLanguageCode =
                    if (AdKit.adKitPref.appLanguageCode == "en") "ur" else "en"

                activity.startActivity(
                    Intent(activity, MainActivity::class.java).putExtra(
                        "languageChange",
                        true
                    ).apply {
                        flags =
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }.also {
                        activity.startActivity(it)
                    }
                )
                activity.finish()
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {

            SectionTitle("Ad formats")

            // Two tiles per row
            formats.chunked(2).forEach { pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    pair.forEach { FormatTile(it, Modifier.weight(1f)) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            SectionTitle("More")

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MenuRow("💎", "Subscription", "Premium plans & billing", gotoSubscription)
                RowDivider()
                MenuRow("📄", "Main Screen 2", "Second Compose screen", gotoMainScreen2)
                RowDivider()
                MenuRow("🧱", "Main XML Activity", "Same ads with XML views") {
                    activity.startActivity(Intent(activity, MainXmlActivity::class.java))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            SectionTitle("Sponsored")

            AdKitNativeAdView(
                nativeControllerConfig = NativeControllerConfig(
                    placementKey = "large_native",
                    adIdKey = "large_native"
                ),
                adCallBack = emptyAdCallback()
            )
        }
    }
}

@Composable
private fun Header(onChangeLanguage: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.linearGradient(listOf(Indigo, IndigoDark)))
            .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 26.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Text("🚀", fontSize = 22.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "AdKit Demo",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "MonetizeKit · Next-Gen SDK",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(com.test.compose.adslibrary.R.string.hello),
                fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.9f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onChangeLanguage,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = IndigoDark
                )
            ) {
                Text(
                    text = "🌐  Change Language (${AdKit.adKitPref.appLanguageCode.uppercase()})",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = Muted,
        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
    )
}

@Composable
private fun FormatTile(format: AdFormat, modifier: Modifier = Modifier) {
    Card(
        onClick = format.onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(format.tint.copy(alpha = 0.12f))
            ) {
                Text(format.emoji, fontSize = 20.sp)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = format.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = format.caption,
                fontSize = 12.sp,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MenuRow(emoji: String, title: String, caption: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Indigo.copy(alpha = 0.10f))
            ) {
                Text(emoji, fontSize = 18.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Text(caption, fontSize = 12.sp, color = Muted)
            }
            Text("›", fontSize = 24.sp, color = Muted)
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        color = Color(0xFFECEEFA),
        modifier = Modifier.padding(start = 68.dp)
    )
}

@Composable
fun ExitDialog(onDismissRequest: () -> Unit) {

    val activity = LocalActivity.current as Activity

    var destroyNative by remember { mutableStateOf<(() -> Unit)?>(null) }
    var destroyBanner by remember { mutableStateOf<(() -> Unit)?>(null) }

    val dismiss = {
        destroyNative?.invoke()
        destroyBanner?.invoke()
        onDismissRequest()
    }

    Dialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = dismiss
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White)
        ) {

            // HEADER
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 14.dp)) {
                Text(
                    text = "Exit App?",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Are you sure you want to leave?",
                    fontSize = 14.sp,
                    color = Muted
                )
            }

            // ADS
            AdKitBannerAdView(
                bannerControllerConfig = BannerControllerConfig(
                    placementKey = "exit_banner",
                    adIdKey = "banner_common"
                ),
                adCallBack = emptyAdCallback(),
                callCustomDestroy = { destroyBanner = it }
            )

            AdKitNativeAdView(
                nativeControllerConfig = NativeControllerConfig(
                    "exit_native",
                    "native_common",
                    loadNextAd = false
                ),
                adCallBack = emptyAdCallback(),
                callCustomDestroy = { destroyNative = it }
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                DemoSecondaryButton("Stay", Modifier.weight(1f)) { dismiss() }
                DemoPrimaryButton("Exit", Modifier.weight(1f)) { activity.finish() }
            }
        }
    }
}