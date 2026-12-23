package com.test.compose.adslibrary.ui.swipeable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.monetize.kit.sdk.core.utils.adtype.SwipeableInterConfig
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import io.monetize.kit.sdk.core.utils.init.AdKit
import io.monetize.kit.sdk.presentation.ui.swipeable.AdKitSwipeableInterstitialView
import kotlinx.coroutines.delay

private const val PAGE_COUNT = 40

// Every 4th page is an ad page
private const val AD_EVERY = 4

private val swipeableConfig = SwipeableInterConfig(
    placementKey = "swipeable_inter",
    adIdKey = "swipeable_inter"
)

private val pageColors = listOf(
    Color(0xFF2E2F6E), Color(0xFF1B5E20), Color(0xFF6A1B9A), Color(0xFFBF360C)
)

private fun isAdPage(page: Int) = page % AD_EVERY == AD_EVERY - 1

@Composable
fun SwipeableInterScreen() {
    val pagerState = rememberPagerState { PAGE_COUNT }

    // Screen hold (seconds) reported by each ad page, and pages whose ad failed
    val holdByPage = remember { mutableStateMapOf<Int, Int>() }
    val failedPages = remember { mutableStateMapOf<Int, String>() }
    val heldPages = remember { mutableStateMapOf<Int, Boolean>() }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var scrollLocked by remember { mutableStateOf(false) }

    // Have the first ad ready before the user reaches the first ad page
    LaunchedEffect(Unit) {
        AdKit.swipeableInterHelper.preload(swipeableConfig)
    }

    // Start the hold only once the pager has settled on the ad page, never mid-swipe
    val settledPage = pagerState.settledPage
    val settledHold = holdByPage[settledPage] ?: 0
    LaunchedEffect(settledPage, settledHold) {
        if (settledHold <= 0 || heldPages[settledPage] == true) return@LaunchedEffect
        heldPages[settledPage] = true
        scrollLocked = true
        try {
            for (left in settledHold downTo 1) {
                secondsLeft = left
                delay(1000)
            }
        } finally {
            secondsLeft = 0
            scrollLocked = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        VerticalPager(
            state = pagerState,
            userScrollEnabled = !scrollLocked,
            // Composes the next page early, so an ad page has its ad before it is reached
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            if (isAdPage(page) && failedPages[page] == null) {
                AdKitSwipeableInterstitialView(
                    swipeableInterConfig = swipeableConfig,
                    adCallBack = object : AdCallBack {
                        override fun onAdFailed(reason: String) {
                            // In a real feed, drop the ad page instead
                            failedPages[page] = reason
                        }

                        override fun onAdShow() {}
                        override fun onAdClick() {}
                    },
                    onAdReady = { holdSeconds -> holdByPage[page] = holdSeconds }
                )
            } else {
                ContentPage(page, failedPages[page])
            }
        }

        if (secondsLeft > 0) {
            Text(
                text = "⏳  Swipe in ${secondsLeft}s",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color(0x99000000), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun ContentPage(page: Int, adError: String?) {
    val base = pageColors[page % pageColors.size]
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(base, base.copy(alpha = 0.8f).compositeOver(Color.Black)))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "${page + 1}",
                color = Color.White.copy(alpha = 0.25f),
                fontSize = 120.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = if (adError != null) "Ad page" else "Content page",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (adError != null) "No ad: $adError" else "Every 4th page is an ad",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }

        if (adError == null) {
            Text(
                text = "👆  Swipe up",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 48.dp)
                    .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(50))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
    }
}
