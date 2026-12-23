package io.monetize.kit.sdk.ads.swipeable

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.swipeableinterstitial.SwipeableInterstitialAd
import com.google.android.libraries.ads.mobile.sdk.swipeableinterstitial.SwipeableInterstitialAdRequest
import io.monetize.kit.sdk.ads.preload.AdKitPreloader
import io.monetize.kit.sdk.ads.preload.PreloadFormat
import io.monetize.kit.sdk.core.utils.adtype.SwipeableInterConfig
import io.monetize.kit.sdk.core.utils.firebaseBoolean
import io.monetize.kit.sdk.core.utils.firebaseLong
import io.monetize.kit.sdk.core.utils.init.AdKit

internal class ReadySwipeableAd(
    val ad: SwipeableInterstitialAd,
    val adUnitId: String,
    private val loadedAt: Long,
) {
    fun isExpired() = System.currentTimeMillis() - loadedAt >= PreloadFormat.SWIPEABLE_INTER.expiryMillis
}

/**
 * Keeps swipeable interstitial ads ready with the SDK's Preloading API (SwipeableInterstitialAdPreloader, through
 * AdKitPreloader), so an ad page in the app's pager can show one right away. Each ad unit of an ad ID key has its own
 * preloader; once started, the SDK keeps its buffer filled and loads the next ad after each one is used.
 *
 * Swipeable interstitials are not shown with show(): the ad is a view that the app places on a
 * full-screen page of its own swipe feed, see AdKitSwipeableInterstitialView /
 * AdKitSwipeableInterstitialViewXml.
 *
 * All state lives on the main thread; preloader results are posted to it.
 */
class AdKitSwipeableInterHelper private constructor() {

    companion object {
        private const val TAG = "AdKit_Swipeable"

        @Volatile
        private var instance: AdKitSwipeableInterHelper? = null

        internal fun getInstance(): AdKitSwipeableInterHelper {
            return instance ?: synchronized(this) {
                instance ?: AdKitSwipeableInterHelper().also { instance = it }
            }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    // Ads taken from a preloader whose page was gone before they were shown; used before the preloader's
    private val returnedAds = mutableMapOf<String, ArrayDeque<ReadySwipeableAd>>()

    /** Starts preloading ads for [swipeableInterConfig] (no-op if already preloading). */
    fun preload(swipeableInterConfig: SwipeableInterConfig) {
        onMain {
            if (blockReason(swipeableInterConfig) == null) startPreloader(swipeableInterConfig)
        }
    }

    /** True when an ad for [swipeableInterConfig] is loaded and can be shown right away. */
    fun hasAd(swipeableInterConfig: SwipeableInterConfig): Boolean =
        returnedAds[swipeableInterConfig.adIdKey].orEmpty().any { !it.isExpired() } ||
                AdKitPreloader.isAvailable(PreloadFormat.SWIPEABLE_INTER, ids(swipeableInterConfig))

    /** Stops preloading swipeable interstitials and destroys every ad that is loaded but not shown yet. */
    fun destroyReadyAds() {
        onMain {
            returnedAds.values.forEach { queue -> queue.forEach { it.ad.destroy() } }
            returnedAds.clear()
            AdKitPreloader.destroy(PreloadFormat.SWIPEABLE_INTER)
        }
    }

    // Null when an ad may be requested, otherwise the reason it can't
    internal fun blockReason(config: SwipeableInterConfig): String? = when {
        AdKit.initializer.getDisableAds() -> "ads are disabled in app class"
        !firebaseBoolean("${config.placementKey}_isAdEnable", false) ->
            "${config.placementKey} is disabled from remote config"

        AdKit.adKitPref.isAppPurchased -> "app is purchased"
        !AdKit.internetController.isConnected -> "no internet connection"
        else -> null
    }

    /**
     * Main thread. Hands a ready ad over right away, or as soon as the preloader has one. The consumer returns false
     * when it no longer wants the ad (its page is gone), so the ad is kept for the next page. Returns a function that
     * cancels the wait.
     */
    internal fun requestAd(
        config: SwipeableInterConfig,
        consumer: (ReadySwipeableAd?, String?) -> Boolean,
    ): () -> Unit {
        val key = config.adIdKey
        val ids = ids(config)
        if (ids.isEmpty()) {
            consumer(null, "no swipeable interstitial ad unit id for $key")
            return {}
        }

        takeReady(config)?.let { ready ->
            if (!consumer(ready, null)) putBack(key, ready)
            return {}
        }

        var cancelled = false
        var cancelWait: (() -> Unit)? = null
        fun awaitAd() {
            cancelWait = AdKitPreloader.awaitNext(PreloadFormat.SWIPEABLE_INTER, ids) { loaded, reason ->
                cancelWait = null
                if (cancelled) return@awaitNext
                if (!loaded) {
                    consumer(null, "$key $reason")
                    return@awaitNext
                }
                // Another page may have taken it first: then wait for the next one
                val ready = takeReady(config)
                if (ready == null) {
                    awaitAd()
                } else if (!consumer(ready, null)) {
                    putBack(key, ready)
                }
            }
        }
        awaitAd()
        startPreloader(config)
        return {
            cancelled = true
            cancelWait?.invoke()
            cancelWait = null
        }
    }

    private fun ids(config: SwipeableInterConfig) =
        AdKit.swipeableInterIdManager.getSwipeableInterIds(config.adIdKey)

    private fun startPreloader(config: SwipeableInterConfig) {
        // {placementKey}_isScreenHold = false turns screen holds off without touching the maximum
        val maxHold = if (firebaseBoolean("${config.placementKey}_isScreenHold", true)) {
            firebaseLong("${config.placementKey}_maxScreenHold", 0L).toInt()
        } else {
            0
        }
        Log.d(TAG, "${config.adIdKey} preload (max screen hold ${maxHold}s)")
        AdKitPreloader.start(PreloadFormat.SWIPEABLE_INTER, ids(config)) { id ->
            SwipeableInterstitialAdRequest.Builder(id).apply {
                // 0 = no screen hold; holds unlock more demand but block swiping for a while
                if (maxHold > 0) setMaxScreenHoldDurationSeconds(maxHold)
            }.build()
        }
    }

    // A returned ad first, else the preloader's (next ad unit in rotation first)
    private fun takeReady(config: SwipeableInterConfig): ReadySwipeableAd? {
        val key = config.adIdKey
        returnedAds[key]?.let { queue ->
            while (queue.isNotEmpty()) {
                val next = queue.removeFirst()
                if (!next.isExpired()) return next
                next.ad.destroy()
            }
            returnedAds.remove(key)
        }

        val count = ids(config).size
        val (id, ad, loadedAt) = AdKitPreloader.pollSwipeable(count) {
            AdKit.swipeableInterIdManager.getNextSwipeableInterId(key)
        } ?: return null
        Log.d(TAG, "$key ad from $id, screen hold ${ad.getScreenHoldDuration()}s")
        return ReadySwipeableAd(ad, id, loadedAt)
    }

    private fun putBack(key: String, ready: ReadySwipeableAd) {
        returnedAds.getOrPut(key) { ArrayDeque() }.addFirst(ready)
    }

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }
}
