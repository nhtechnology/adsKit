package com.test.compose.adslibrary.ui.main2

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.test.compose.adslibrary.ui.common.DemoColors
import com.test.compose.adslibrary.ui.common.DemoScreen
import com.test.compose.adslibrary.ui.common.DemoSectionTitle
import io.monetize.kit.sdk.core.utils.adtype.NativeControllerConfig
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import io.monetize.kit.sdk.presentation.ui.native_ad.AdKitNativeAdView

@Composable
fun MainScreen2() {

    var screenType by remember { mutableIntStateOf(1) }

    DemoScreen(
        title = "Main Screen 2",
        subtitle = "Swap the native layout in place",
        scrollable = false
    ) {
        // Segmented switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Color.White)
                .padding(4.dp)
        ) {
            Segment("Large native", screenType == 1, Modifier.weight(1f)) { screenType = 1 }
            Segment("Small native", screenType == 2, Modifier.weight(1f)) { screenType = 2 }
        }

        Spacer(modifier = Modifier.height(24.dp))
        DemoSectionTitle(if (screenType == 1) "large_native" else "small_native")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.TopCenter
        ) {
            Screen1(screenType = screenType)
        }
    }
}

@Composable
private fun Segment(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) DemoColors.Indigo else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else DemoColors.Muted
        )
    }
}

@Composable
fun Screen1(
    screenType: Int
) {

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {

        LaunchedEffect(screenType) {
            Log.d("sdfsfsdfsf", "Screen1: $screenType")
        }

        val config = if (screenType == 1) {
            NativeControllerConfig("large_native", "large_native")
        } else {
            NativeControllerConfig("small_native_1", "small_native")
        }

        AdKitNativeAdView(
            nativeControllerConfig = config,
            adCallBack = object : AdCallBack {

                override fun onAdFailed(reason: String) {
                    Log.d("Screen1", "failed: $reason")
                }

                override fun onAdShow() {}

                override fun onAdClick() {}
            }
        )
    }
}
