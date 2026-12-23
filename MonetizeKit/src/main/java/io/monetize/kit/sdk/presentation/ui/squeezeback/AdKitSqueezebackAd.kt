package io.monetize.kit.sdk.presentation.ui.squeezeback

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import io.monetize.kit.sdk.core.utils.adtype.SqueezebackAdConfig
import io.monetize.kit.sdk.core.utils.adtype.SqueezebackAdScope
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import io.monetize.kit.sdk.core.utils.init.AdKit
import io.monetize.kit.sdk.presentation.ui.rememberAdCallBack

/**
 * Shows a squeezeback ad while this composable is in composition. It draws nothing itself: the SDK shrinks the
 * screen's content and shows a native ad around it. Portrait only.
 *
 * With [SqueezebackAdScope.SCREEN] the ad is hidden when this composable leaves composition (e.g. the user navigates
 * to another screen). With [SqueezebackAdScope.APPLICATION] it stays until [io.monetize.kit.sdk.ads.squeezeback.AdKitSqueezebackAdHelper.hide]
 * or the user closes it.
 *
 * @param adCallBack onAdFailed (no ad / not shown), onAdShow (impression), onAdClick.
 * @param onAdHidden called once the ad is gone (hidden, closed by the user, or its screen destroyed).
 */
@Composable
fun AdKitSqueezebackAd(
    squeezebackAdConfig: SqueezebackAdConfig,
    adCallBack: AdCallBack? = null,
    onAdHidden: (() -> Unit)? = null,
) {
    val activity = LocalActivity.current as Activity
    val stableAdCallBack = rememberAdCallBack(adCallBack)
    val currentOnAdHidden by rememberUpdatedState(onAdHidden)

    DisposableEffect(squeezebackAdConfig) {
        AdKit.squeezebackAdHelper.show(activity, squeezebackAdConfig, stableAdCallBack) { currentOnAdHidden?.invoke() }
        onDispose {
            // Only this placement's ad: the next screen may already show its own
            if (squeezebackAdConfig.scope == SqueezebackAdScope.SCREEN) AdKit.squeezebackAdHelper.hide(squeezebackAdConfig)
        }
    }
}
