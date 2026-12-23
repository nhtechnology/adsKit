package io.monetize.kit.sdk.presentation.ui.swipeable

import android.app.Activity
import android.widget.FrameLayout
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import io.monetize.kit.sdk.ads.swipeable.SwipeableInterViewController
import io.monetize.kit.sdk.core.utils.adtype.SwipeableInterConfig
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import io.monetize.kit.sdk.presentation.ui.rememberAdCallBack

/**
 * A swipeable interstitial ad page. Put it on a full-screen page of your own pager
 * (VerticalPager / HorizontalPager); the ad is destroyed when the page leaves composition.
 *
 * @param onAdReady called when the ad is on screen, with the screen hold in seconds (0 = none).
 *   When it is above 0, keep swiping locked for that long once the pager has settled on this page.
 * @param adCallBack onAdFailed (skip or remove the page), onAdShow (impression), onAdClick.
 */
@Composable
fun AdKitSwipeableInterstitialView(
    swipeableInterConfig: SwipeableInterConfig,
    modifier: Modifier = Modifier.fillMaxSize(),
    adCallBack: AdCallBack? = null,
    onAdReady: ((screenHoldSeconds: Int) -> Unit)? = null,
) {
    val activity = LocalActivity.current as Activity
    val stableAdCallBack = rememberAdCallBack(adCallBack)
    val currentOnAdReady by rememberUpdatedState(onAdReady)

    // A different config at the same spot is a different ad page
    key(swipeableInterConfig) {
        val controller = remember { SwipeableInterViewController() }
        DisposableEffect(controller) {
            onDispose { controller.destroy() }
        }

        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                FrameLayout(ctx).also { frame ->
                    // Set up once per view; update{} would run on every recomposition
                    controller.load(
                        activity = activity,
                        frame = frame,
                        config = swipeableInterConfig,
                        adCallBack = stableAdCallBack,
                        onAdReady = { holdSeconds -> currentOnAdReady?.invoke(holdSeconds) }
                    )
                }
            }
        )
    }
}
