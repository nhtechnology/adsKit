package com.test.compose.adslibrary.ui.splash.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.test.compose.adslibrary.ui.common.DemoColors
import com.test.compose.adslibrary.ui.common.DemoPrimaryButton
import com.test.compose.adslibrary.ui.splash.state.SplashScreenState

@Composable
fun SplashScreenContent(
    state: SplashScreenState,
    showAd: () -> Unit
) {

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DemoColors.Background)
    ) {

        // Logo and app name, centered
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(DemoColors.Header)
            ) {
                Text("🚀", fontSize = 44.sp)
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "AdKit Demo",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = DemoColors.Ink
            )
            Text(
                text = "MonetizeKit · Google Mobile Ads SDK",
                fontSize = 14.sp,
                color = DemoColors.Muted
            )
        }

        // Ad state, near the bottom
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 32.dp, vertical = 56.dp)
        ) {
            when {

                // 1️⃣ AD LOADING STATE
                !state.onAdLoaded -> {
                    CircularProgressIndicator(
                        color = DemoColors.Indigo,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Preparing Experience...",
                        color = DemoColors.Muted,
                        fontWeight = FontWeight.Medium
                    )
                }

                // 2️⃣ AUTO SHOW MODE (no UI needed)
                state.onAdLoaded && state.loadAndShow -> {
                    CircularProgressIndicator(
                        color = DemoColors.Indigo,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Launching Ad...",
                        color = DemoColors.Muted,
                        fontWeight = FontWeight.Medium
                    )
                }

                // 3️⃣ MANUAL SHOW MODE (button)
                state.onAdLoaded && !state.loadAndShow -> {
                    Text(
                        text = "🎬  Ad Ready",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = DemoColors.Ink
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap below to continue",
                        color = DemoColors.Muted,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    DemoPrimaryButton(
                        text = "Show Ad & Continue",
                        onClick = showAd,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        }
    }
}
