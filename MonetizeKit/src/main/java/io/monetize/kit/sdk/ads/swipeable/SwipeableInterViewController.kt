package io.monetize.kit.sdk.ads.swipeable

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.swipeableinterstitial.SwipeableInterstitialAd
import com.google.android.libraries.ads.mobile.sdk.swipeableinterstitial.SwipeableInterstitialAdEventCallback
import io.monetize.kit.sdk.core.utils.adtype.SwipeableInterConfig
import io.monetize.kit.sdk.core.utils.appflyer.postAdImpression
import io.monetize.kit.sdk.core.utils.appflyer.revenueListener
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import io.monetize.kit.sdk.core.utils.firebaseBoolean
import io.monetize.kit.sdk.core.utils.init.AdKit

/**
 * One ad page: takes a ready ad (or waits for one), puts its view into [frame] and owns the ad
 * until [destroy]. Shared by the Compose and XML views. Main thread only.
 */
internal class SwipeableInterViewController {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var frame: ViewGroup? = null
    private var ad: SwipeableInterstitialAd? = null
    private var requested = false
    private var destroyed = false

    // Cancels the wait for the preloader's next ad when the page goes away first
    private var cancelRequest: (() -> Unit)? = null

    fun load(
        activity: Activity,
        frame: ViewGroup,
        config: SwipeableInterConfig,
        adCallBack: AdCallBack?,
        onAdReady: ((screenHoldSeconds: Int) -> Unit)?,
    ) {
        if (requested || destroyed) return
        requested = true
        this.frame = frame

        val helper = AdKit.swipeableInterHelper
        helper.blockReason(config)?.let { reason ->
            adCallBack?.onAdFailed(reason)
            return
        }

        cancelRequest = helper.requestAd(config) { ready, error ->
            cancelRequest = null
            when {
                // The page is gone: let the helper keep the ad for the next page
                destroyed || activity.isFinishing || activity.isDestroyed -> false
                ready == null -> {
                    adCallBack?.onAdFailed(error ?: "${config.placementKey} failed to load")
                    true
                }

                else -> {
                    show(activity, frame, config, ready, adCallBack, onAdReady)
                    true
                }
            }
        }
    }

    private fun show(
        activity: Activity,
        frame: ViewGroup,
        config: SwipeableInterConfig,
        ready: ReadySwipeableAd,
        adCallBack: AdCallBack?,
        onAdReady: ((screenHoldSeconds: Int) -> Unit)?,
    ) {
        val swipeableAd = ready.ad
        ad = swipeableAd
        swipeableAd.adEventCallback = object : SwipeableInterstitialAdEventCallback {
            override fun onAdPaid(value: AdValue) {
                revenueListener(ready.adUnitId, value, "SwipeableInterstitial")
            }

            override fun onAdImpression() {
                mainHandler.post {
                    postAdImpression("SwipeableInterstitial")
                    if (!destroyed) adCallBack?.onAdShow()
                }
            }

            override fun onAdClicked() {
                mainHandler.post {
                    if (!destroyed) adCallBack?.onAdClick()
                }
            }
        }

        try {
            val adView = swipeableAd.getView(activity)
            (adView.parent as? ViewGroup)?.removeView(adView)
            frame.removeAllViews()
            frame.addView(
                adView,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            onAdReady?.invoke(swipeableAd.getScreenHoldDuration())
        } catch (e: Exception) {
            destroy()
            adCallBack?.onAdFailed("${config.placementKey} could not be shown: ${e.message}")
            return
        }

        // No reload here: the SDK preloader loads the next ad as soon as this one was taken from it
    }

    fun destroy() {
        destroyed = true
        cancelRequest?.invoke()
        cancelRequest = null
        frame?.removeAllViews()
        frame = null
        ad?.destroy()
        ad = null
    }
}
