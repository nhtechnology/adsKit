package io.monetize.kit.sdk.presentation.ui.pip

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import io.monetize.kit.sdk.core.utils.adtype.PipAdConfig
import io.monetize.kit.sdk.core.utils.adtype.PipAdScope
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import io.monetize.kit.sdk.core.utils.init.AdKit
import io.monetize.kit.sdk.presentation.ui.rememberAdCallBack

/**
 * Shows a picture-in-picture (floating) ad while this composable is in composition. It draws nothing itself:
 * the SDK puts the ad in a floating window over the screen.
 *
 * With [PipAdScope.SCREEN] the ad is hidden when this composable leaves composition (e.g. the user navigates
 * to another screen). With [PipAdScope.APPLICATION] it stays until [io.monetize.kit.sdk.ads.pip.AdKitPipAdHelper.hide]
 * or the user closes it.
 *
 * @param adCallBack onAdFailed (no ad / not shown), onAdShow (impression), onAdClick.
 * @param onAdHidden called once the ad is gone (hidden, closed by the user, or its screen destroyed).
 */
@Composable
fun AdKitPictureInPictureAd(
    pipAdConfig: PipAdConfig,
    adCallBack: AdCallBack? = null,
    onAdHidden: (() -> Unit)? = null,
) {
    val activity = LocalActivity.current as Activity
    val stableAdCallBack = rememberAdCallBack(adCallBack)
    val currentOnAdHidden by rememberUpdatedState(onAdHidden)

    DisposableEffect(pipAdConfig) {
        AdKit.pipAdHelper.show(activity, pipAdConfig, stableAdCallBack) { currentOnAdHidden?.invoke() }
        onDispose {
            // Only this placement's ad: the next screen may already show its own
            if (pipAdConfig.scope == PipAdScope.SCREEN) AdKit.pipAdHelper.hide(pipAdConfig)
        }
    }
}
