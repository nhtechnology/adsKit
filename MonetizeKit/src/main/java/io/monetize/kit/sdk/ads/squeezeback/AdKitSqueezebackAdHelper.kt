package io.monetize.kit.sdk.ads.squeezeback

import android.app.Activity
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.squeezeback.SqueezebackAd
import com.google.android.libraries.ads.mobile.sdk.squeezeback.SqueezebackAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.squeezeback.SqueezebackAdOptions
import com.google.android.libraries.ads.mobile.sdk.squeezeback.SqueezebackAdRequest
import io.monetize.kit.sdk.core.utils.adtype.SqueezebackAdConfig
import io.monetize.kit.sdk.core.utils.adtype.SqueezebackAdScope
import io.monetize.kit.sdk.core.utils.appflyer.postAdImpression
import io.monetize.kit.sdk.core.utils.appflyer.revenueListener
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import io.monetize.kit.sdk.core.utils.firebaseBoolean
import io.monetize.kit.sdk.core.utils.init.AdKit
import java.lang.ref.WeakReference

private class ReadySqueezebackAd(val ad: SqueezebackAd, val adUnitId: String, private val loadedAt: Long) {
    fun isExpired() = System.currentTimeMillis() - loadedAt >= EXPIRY_MS

    private companion object {
        // Google gives no expiry for this format; use the interstitial one (1 hour)
        const val EXPIRY_MS = 60 * 60 * 1000L
    }
}

/**
 * Squeezeback ads: the SDK shrinks the app content into a smaller view and shows a native ad in the space
 * around it, so the user can keep using the app while the ad is visible. Beta format of the Next-Gen SDK.
 *
 * Only one squeezeback ad is on screen at a time: [show] hides the one already showing.
 * Portrait only: [show] fails in landscape, and rotating to landscape hides the ad.
 * A hidden or dismissed ad can't be shown again, so it is destroyed. Ready ads expire after 1 hour.
 *
 * All state lives on the main thread; SDK callbacks arrive on a background thread and are posted.
 */
class AdKitSqueezebackAdHelper private constructor() {

    companion object {
        private const val TAG = "AdKit_Squeezeback"

        @Volatile
        private var instance: AdKitSqueezebackAdHelper? = null

        internal fun getInstance(): AdKitSqueezebackAdHelper {
            return instance ?: synchronized(this) {
                instance ?: AdKitSqueezebackAdHelper().also { instance = it }
            }
        }
    }

    private class Showing(
        val ad: SqueezebackAd,
        val config: SqueezebackAdConfig,
        val adCallBack: AdCallBack?,
        val onAdHidden: (() -> Unit)?,
        val removeObserver: () -> Unit,
    )

    private class PendingShow(
        val activity: WeakReference<Activity>,
        val config: SqueezebackAdConfig,
        val adCallBack: AdCallBack?,
        val onAdHidden: (() -> Unit)?,
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private val readyAds = mutableMapOf<String, ArrayDeque<ReadySqueezebackAd>>()
    private val loading = mutableSetOf<String>()
    private var showing: Showing? = null
    private var pending: PendingShow? = null

    /** True while a squeezeback ad is on screen. */
    val isShowing: Boolean get() = showing != null

    /** Loads one ad for [squeezebackAdConfig] in the background if none is ready yet. */
    fun preload(squeezebackAdConfig: SqueezebackAdConfig) {
        onMain {
            if (blockReason(squeezebackAdConfig) == null && !hasReadyAd(squeezebackAdConfig.adIdKey)) {
                load(squeezebackAdConfig)
            }
        }
    }

    /** True when an ad for [squeezebackAdConfig] is loaded and can be shown right away. */
    fun hasAd(squeezebackAdConfig: SqueezebackAdConfig): Boolean = hasReadyAd(squeezebackAdConfig.adIdKey)

    /**
     * Shows a squeezeback ad in [activity]: right away when one is ready, otherwise as soon as it has loaded
     * (unless [hide] is called first, the activity is gone, or it is in landscape by then).
     * While this placement is still waiting for its ad, further calls for it are ignored (no second request).
     *
     * @param adCallBack onAdFailed (no ad / not shown / landscape), onAdShow (impression), onAdClick.
     * @param onAdHidden called once the shown ad is gone: [hide], the user closed it, rotation to landscape,
     *   or (SCREEN scope) its screen was destroyed.
     */
    fun show(
        activity: Activity,
        squeezebackAdConfig: SqueezebackAdConfig,
        adCallBack: AdCallBack? = null,
        onAdHidden: (() -> Unit)? = null,
    ) {
        onMain {
            val config = squeezebackAdConfig
            // Same placement is still waiting for its ad (not loaded or failed yet), e.g. a double tap: ignore this call
            if (pending?.config?.placementKey == config.placementKey) {
                Log.d(TAG, "${config.placementKey} show ignored: a request is already pending")
                return@onMain
            }
            blockReason(config)?.let { reason ->
                adCallBack?.onAdFailed(reason)
                return@onMain
            }
            // The SDK can't show it in landscape; keep any ready ad for later instead of wasting it
            if (activity.isLandscape()) {
                Log.d(TAG, "${config.placementKey} show refused: landscape (portrait only)")
                adCallBack?.onAdFailed("${config.placementKey}: squeezeback ads are portrait only")
                return@onMain
            }
            // One squeezeback ad at a time
            hideCurrent()
            cancelPending("${pending?.config?.placementKey} replaced by ${config.placementKey}")

            val ready = takeReady(config.adIdKey)
            if (ready != null) {
                present(activity, config, ready, adCallBack, onAdHidden)
            } else {
                pending = PendingShow(WeakReference(activity), config, adCallBack, onAdHidden)
                load(config)
            }
        }
    }

    /** Hides the squeezeback ad that is showing (and cancels one waiting to load); the app content goes back to full size. */
    fun hide() {
        onMain {
            cancelPending(null)
            hideCurrent()
        }
    }

    /** Hides the ad only if it (or the show waiting to load) belongs to [squeezebackAdConfig]'s placement. */
    fun hide(squeezebackAdConfig: SqueezebackAdConfig) {
        onMain {
            if (pending?.config?.placementKey == squeezebackAdConfig.placementKey) cancelPending(null)
            if (showing?.config?.placementKey == squeezebackAdConfig.placementKey) hideCurrent()
        }
    }

    /** Destroys every ad that is loaded but not shown yet. */
    fun destroyReadyAds() {
        onMain {
            readyAds.values.forEach { queue -> queue.forEach { it.ad.destroy() } }
            readyAds.clear()
        }
    }

    // Null when an ad may be requested, otherwise the reason it can't
    private fun blockReason(config: SqueezebackAdConfig): String? = when {
        AdKit.initializer.getDisableAds() -> "ads are disabled in app class"
        !firebaseBoolean("${config.placementKey}_isAdEnable", false) ->
            "${config.placementKey} is disabled from remote config"

        AdKit.adKitPref.isAppPurchased -> "app is purchased"
        !AdKit.internetController.isConnected -> "no internet connection"
        else -> null
    }

    private fun Activity.isLandscape() =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private fun hasReadyAd(key: String) = readyAds[key].orEmpty().any { !it.isExpired() }

    private fun takeReady(key: String): ReadySqueezebackAd? {
        val queue = readyAds[key] ?: return null
        while (queue.isNotEmpty()) {
            val next = queue.removeFirst()
            if (!next.isExpired()) return next
            next.ad.destroy()
        }
        return null
    }

    private fun load(config: SqueezebackAdConfig) {
        val key = config.adIdKey
        if (key in loading) return

        val id = AdKit.squeezebackAdIdManager.getNextSqueezebackAdId(key)
        if (id.isNullOrEmpty()) {
            onLoadFailed(key, "no squeezeback ad unit id for $key")
            return
        }

        loading += key
        Log.d(TAG, "$key load")
        try {
            SqueezebackAd.load(
                SqueezebackAdRequest.Builder(id).build(),
                object : AdLoadCallback<SqueezebackAd> {
                    override fun onAdLoaded(ad: SqueezebackAd) {
                        mainHandler.post {
                            loading -= key
                            Log.d(TAG, "$key loaded")
                            onLoaded(key, ReadySqueezebackAd(ad, id, System.currentTimeMillis()))
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        mainHandler.post {
                            loading -= key
                            onLoadFailed(key, "$key is failed with code: ${adError.code}, message: ${adError.message}")
                        }
                    }
                }
            )
        } catch (e: Exception) {
            loading -= key
            onLoadFailed(key, "$key load error: ${e.message}")
        }
    }

    // Shows the ad if a show is waiting for this ad ID key and its activity can still show it; keeps it otherwise
    private fun onLoaded(key: String, ready: ReadySqueezebackAd) {
        val waiting = pending?.takeIf { it.config.adIdKey == key }
        if (waiting == null) {
            readyAds.getOrPut(key) { ArrayDeque() }.addLast(ready)
            return
        }
        pending = null
        val activity = waiting.activity.get()
        val reason = when {
            activity == null || activity.isFinishing || activity.isDestroyed -> "screen was closed before the ad loaded"
            activity.isLandscape() -> "screen is in landscape (squeezeback ads are portrait only)"
            else -> null
        }
        if (reason == null) {
            present(activity!!, waiting.config, ready, waiting.adCallBack, waiting.onAdHidden)
        } else {
            Log.d(TAG, "${waiting.config.placementKey} not shown: $reason (ad kept for later)")
            waiting.adCallBack?.onAdFailed("${waiting.config.placementKey}: $reason")
            readyAds.getOrPut(key) { ArrayDeque() }.addLast(ready)
        }
    }

    private fun onLoadFailed(key: String, reason: String) {
        Log.d(TAG, reason)
        val waiting = pending?.takeIf { it.config.adIdKey == key } ?: return
        pending = null
        waiting.adCallBack?.onAdFailed(reason)
    }

    private fun present(
        activity: Activity,
        config: SqueezebackAdConfig,
        ready: ReadySqueezebackAd,
        adCallBack: AdCallBack?,
        onAdHidden: (() -> Unit)?,
    ) {
        val ad = ready.ad
        ad.adEventCallback = object : SqueezebackAdEventCallback {
            override fun onAdShown() {
                Log.d(TAG, "${config.placementKey} shown")
            }

            override fun onAdImpression() {
                mainHandler.post {
                    postAdImpression("Squeezeback")
                    if (showing?.ad === ad) adCallBack?.onAdShow()
                }
            }

            override fun onAdClicked() {
                mainHandler.post {
                    if (showing?.ad === ad) adCallBack?.onAdClick()
                }
            }

            override fun onAdPaid(value: AdValue) {
                revenueListener(ready.adUnitId, value, "Squeezeback")
            }

            // hide(), the user dismissing it, or rotation to landscape
            override fun onAdHidden() {
                mainHandler.post {
                    Log.d(TAG, "${config.placementKey} hidden")
                    finish(ad)
                }
            }

            override fun onAdFailedToShow(fullScreenContentError: FullScreenContentError) {
                mainHandler.post {
                    Log.d(TAG, "${config.placementKey} failed to show: ${fullScreenContentError.message}")
                    if (showing?.ad === ad) adCallBack?.onAdFailed(
                        "${config.placementKey} failed to show: ${fullScreenContentError.message}"
                    )
                    finish(ad)
                }
            }
        }

        // SCREEN scope: hide (and destroy) the ad with its activity
        val removeObserver = if (config.scope == SqueezebackAdScope.SCREEN) observeDestroy(activity, ad) else ({})
        showing = Showing(ad, config, adCallBack, onAdHidden, removeObserver)
        try {
            Log.d(TAG, "${config.placementKey} show (${config.scope})")
            val color = config.fallbackBackgroundColor
            if (color == null) {
                ad.show(activity)
            } else {
                ad.show(activity, SqueezebackAdOptions.Builder().setFallbackBackgroundColor(color).build())
            }
        } catch (e: Exception) {
            finish(ad)
            adCallBack?.onAdFailed("${config.placementKey} could not be shown: ${e.message}")
        }
    }

    private fun observeDestroy(activity: Activity, ad: SqueezebackAd): () -> Unit {
        val owner = activity as? LifecycleOwner ?: return {}
        val observer = object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                if (showing?.ad === ad) {
                    try {
                        ad.hide()
                    } catch (_: Exception) {
                    }
                    finish(ad)
                }
            }
        }
        owner.lifecycle.addObserver(observer)
        return { owner.lifecycle.removeObserver(observer) }
    }

    private fun hideCurrent() {
        val current = showing ?: return
        try {
            current.ad.hide()
        } catch (_: Exception) {
        }
        // onAdHidden may come later (or not at all); clean up now, it is ignored afterwards
        finish(current.ad)
    }

    // Ad is gone from the screen (it can't be shown again): destroy it, and load the next one if Remote Config asks for it
    private fun finish(ad: SqueezebackAd) {
        val current = showing?.takeIf { it.ad === ad } ?: return
        showing = null
        current.removeObserver()
        try {
            ad.destroy()
        } catch (_: Exception) {
        }
        current.onAdHidden?.invoke()
        if (firebaseBoolean("${current.config.adIdKey}_loadNewAd", false)) preload(current.config)
    }

    private fun cancelPending(reason: String?) {
        val waiting = pending ?: return
        pending = null
        if (reason != null) waiting.adCallBack?.onAdFailed(reason)
    }

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }
}
