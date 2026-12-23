package io.monetize.kit.sdk.ads.swipeable

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.swipeableinterstitial.SwipeableInterstitialAd
import com.google.android.libraries.ads.mobile.sdk.swipeableinterstitial.SwipeableInterstitialAdRequest
import io.monetize.kit.sdk.core.utils.adtype.SwipeableInterConfig
import io.monetize.kit.sdk.core.utils.firebaseBoolean
import io.monetize.kit.sdk.core.utils.firebaseLong
import io.monetize.kit.sdk.core.utils.init.AdKit

internal class ReadySwipeableAd(
    val ad: SwipeableInterstitialAd,
    val adUnitId: String,
    private val loadedAt: Long,
) {
    fun isExpired() = System.currentTimeMillis() - loadedAt >= EXPIRY_MS

    private companion object {
        // Google gives no expiry for this format; use the interstitial one (1 hour)
        const val EXPIRY_MS = 60 * 60 * 1000L
    }
}

/**
 * Loads swipeable interstitial ads and keeps them ready, so an ad page in the app's pager can
 * show one right away. Ads are shared per [SwipeableInterConfig.adIdKey].
 *
 * Swipeable interstitials are not shown with show(): the ad is a view that the app places on a
 * full-screen page of its own swipe feed, see AdKitSwipeableInterstitialView /
 * AdKitSwipeableInterstitialViewXml.
 *
 * All state lives on the main thread; SDK callbacks arrive on a background thread and are posted.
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
    private val readyAds = mutableMapOf<String, ArrayDeque<ReadySwipeableAd>>()
    private val loading = mutableSetOf<String>()
    private val lastConfig = mutableMapOf<String, SwipeableInterConfig>()

    // A waiter returns false when it no longer wants the ad (its page is gone), so the ad is kept
    private val waiters =
        mutableMapOf<String, MutableList<(ReadySwipeableAd?, String?) -> Boolean>>()

    /** Loads one ad for [swipeableInterConfig] in the background if none is ready yet. */
    fun preload(swipeableInterConfig: SwipeableInterConfig) {
        onMain {
            if (blockReason(swipeableInterConfig) == null && !hasReadyAd(swipeableInterConfig.adIdKey)) {
                load(swipeableInterConfig)
            }
        }
    }

    /** True when an ad for [swipeableInterConfig] is loaded and can be shown right away. */
    fun hasAd(swipeableInterConfig: SwipeableInterConfig): Boolean =
        hasReadyAd(swipeableInterConfig.adIdKey)

    /** Destroys every ad that is loaded but not shown yet. */
    fun destroyReadyAds() {
        onMain {
            readyAds.values.forEach { queue -> queue.forEach { it.ad.destroy() } }
            readyAds.clear()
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

    // Main thread. Hands a ready ad over right away, or as soon as one has loaded
    internal fun requestAd(
        config: SwipeableInterConfig,
        consumer: (ReadySwipeableAd?, String?) -> Boolean,
    ) {
        val key = config.adIdKey
        takeReady(key)?.let { ready ->
            if (!consumer(ready, null)) putBack(key, ready)
            return
        }
        waiters.getOrPut(key) { mutableListOf() }.add(consumer)
        load(config)
    }

    private fun hasReadyAd(key: String) = readyAds[key].orEmpty().any { !it.isExpired() }

    private fun takeReady(key: String): ReadySwipeableAd? {
        val queue = readyAds[key] ?: return null
        while (queue.isNotEmpty()) {
            val next = queue.removeFirst()
            if (!next.isExpired()) return next
            next.ad.destroy()
        }
        return null
    }

    private fun putBack(key: String, ready: ReadySwipeableAd) {
        readyAds.getOrPut(key) { ArrayDeque() }.addFirst(ready)
    }

    private fun load(config: SwipeableInterConfig) {
        val key = config.adIdKey
        lastConfig[key] = config
        if (key in loading) return

        val id = AdKit.swipeableInterIdManager.getNextSwipeableInterId(key)
        if (id.isNullOrEmpty()) {
            deliver(key, null, "no swipeable interstitial ad unit id for $key")
            return
        }

        loading += key
        try {
            // {placementKey}_isScreenHold = false turns screen holds off without touching the maximum
            val maxHold = if (firebaseBoolean("${config.placementKey}_isScreenHold", true)) {
                firebaseLong("${config.placementKey}_maxScreenHold", 0L).toInt()
            } else {
                0
            }
            val request = SwipeableInterstitialAdRequest.Builder(id).apply {
                // 0 = no screen hold; holds unlock more demand but block swiping for a while
                if (maxHold > 0) setMaxScreenHoldDurationSeconds(maxHold)
            }.build()

            Log.d(TAG, "$key load (max screen hold ${maxHold}s)")
            SwipeableInterstitialAd.load(
                request,
                object : AdLoadCallback<SwipeableInterstitialAd> {
                    override fun onAdLoaded(ad: SwipeableInterstitialAd) {
                        mainHandler.post {
                            loading -= key
                            Log.d(TAG, "$key loaded, screen hold ${ad.getScreenHoldDuration()}s")
                            deliver(key, ReadySwipeableAd(ad, id, System.currentTimeMillis()), null)
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        mainHandler.post {
                            loading -= key
                            val reason =
                                "$key is failed with code: ${adError.code}, message: ${adError.message}"
                            Log.d(TAG, reason)
                            deliver(key, null, reason)
                        }
                    }
                }
            )
        } catch (e: Exception) {
            loading -= key
            deliver(key, null, "$key load error: ${e.message}")
        }
    }

    // Gives a loaded ad to the first waiter that still wants it; keeps it if none does
    private fun deliver(key: String, ready: ReadySwipeableAd?, error: String?) {
        val list = waiters.remove(key).orEmpty()
        if (ready == null) {
            list.forEach { it(null, error) }
            return
        }

        var taken = false
        val stillWaiting = mutableListOf<(ReadySwipeableAd?, String?) -> Boolean>()
        for (waiter in list) {
            if (taken) stillWaiting += waiter
            else taken = waiter(ready, null)
        }
        if (!taken) putBack(key, ready)

        // More pages are waiting than ads were loaded: load the next one
        if (stillWaiting.isNotEmpty()) {
            waiters.getOrPut(key) { mutableListOf() }.addAll(stillWaiting)
            lastConfig[key]?.let { load(it) }
        }
    }

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }
}
