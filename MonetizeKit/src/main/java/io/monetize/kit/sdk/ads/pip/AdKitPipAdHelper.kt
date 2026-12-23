package io.monetize.kit.sdk.ads.pip

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.pip.PictureInPictureAd
import com.google.android.libraries.ads.mobile.sdk.pip.PictureInPictureAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.pip.PictureInPictureAdOptions
import com.google.android.libraries.ads.mobile.sdk.pip.PictureInPictureAdPosition
import com.google.android.libraries.ads.mobile.sdk.pip.PictureInPictureAdPresentationScope
import com.google.android.libraries.ads.mobile.sdk.pip.PictureInPictureAdRequest
import io.monetize.kit.sdk.core.utils.adtype.PipAdConfig
import io.monetize.kit.sdk.core.utils.adtype.PipAdPosition
import io.monetize.kit.sdk.core.utils.adtype.PipAdScope
import io.monetize.kit.sdk.core.utils.appflyer.postAdImpression
import io.monetize.kit.sdk.core.utils.appflyer.revenueListener
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import io.monetize.kit.sdk.core.utils.firebaseBoolean
import io.monetize.kit.sdk.core.utils.firebaseString
import io.monetize.kit.sdk.core.utils.init.AdKit
import java.lang.ref.WeakReference

private class ReadyPipAd(val ad: PictureInPictureAd, val adUnitId: String, private val loadedAt: Long) {
    fun isExpired() = System.currentTimeMillis() - loadedAt >= EXPIRY_MS

    private companion object {
        // Google gives no expiry for this format; use the interstitial one (1 hour)
        const val EXPIRY_MS = 60 * 60 * 1000L
    }
}

/**
 * Picture-in-picture ads: a small floating ad window drawn by the SDK on top of the app's content
 * (articles, feeds, gameplay). The user can move it and close it.
 *
 * Only one picture-in-picture ad is on screen at a time: [show] hides the one already showing.
 * Ready ads are kept per [PipAdConfig.adIdKey] and expire after 1 hour.
 *
 * All state lives on the main thread; SDK callbacks arrive on a background thread and are posted.
 */
class AdKitPipAdHelper private constructor() {

    companion object {
        private const val TAG = "AdKit_Pip"

        @Volatile
        private var instance: AdKitPipAdHelper? = null

        internal fun getInstance(): AdKitPipAdHelper {
            return instance ?: synchronized(this) {
                instance ?: AdKitPipAdHelper().also { instance = it }
            }
        }
    }

    private class Showing(
        val ad: PictureInPictureAd,
        val config: PipAdConfig,
        val adCallBack: AdCallBack?,
        val onAdHidden: (() -> Unit)?,
        val removeObserver: () -> Unit,
    )

    private class PendingShow(
        val activity: WeakReference<Activity>,
        val config: PipAdConfig,
        val adCallBack: AdCallBack?,
        val onAdHidden: (() -> Unit)?,
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private val readyAds = mutableMapOf<String, ArrayDeque<ReadyPipAd>>()
    private val loading = mutableSetOf<String>()
    private var showing: Showing? = null
    private var pending: PendingShow? = null

    /** True while a picture-in-picture ad is on screen. */
    val isShowing: Boolean get() = showing != null

    /** Loads one ad for [pipAdConfig] in the background if none is ready yet. */
    fun preload(pipAdConfig: PipAdConfig) {
        onMain {
            if (blockReason(pipAdConfig) == null && !hasReadyAd(pipAdConfig.adIdKey)) load(pipAdConfig)
        }
    }

    /** True when an ad for [pipAdConfig] is loaded and can be shown right away. */
    fun hasAd(pipAdConfig: PipAdConfig): Boolean = hasReadyAd(pipAdConfig.adIdKey)

    /**
     * Shows a picture-in-picture ad over [activity]: right away when one is ready, otherwise as soon as it
     * has loaded (unless [hide] is called first or the activity is gone by then).
     * While this placement is still waiting for its ad, further calls for it are ignored (no second request).
     *
     * @param adCallBack onAdFailed (no ad / not shown), onAdShow (impression), onAdClick.
     * @param onAdHidden called once the shown ad is gone: [hide], the user closed it, or its screen was destroyed.
     */
    fun show(
        activity: Activity,
        pipAdConfig: PipAdConfig,
        adCallBack: AdCallBack? = null,
        onAdHidden: (() -> Unit)? = null,
    ) {
        onMain {
            // Same placement is still waiting for its ad (not loaded or failed yet), e.g. a double tap: ignore this call
            if (pending?.config?.placementKey == pipAdConfig.placementKey) {
                Log.d(TAG, "${pipAdConfig.placementKey} show ignored: a request is already pending")
                return@onMain
            }
            blockReason(pipAdConfig)?.let { reason ->
                adCallBack?.onAdFailed(reason)
                return@onMain
            }
            // One floating ad at a time
            hideCurrent()
            cancelPending("${pending?.config?.placementKey} replaced by ${pipAdConfig.placementKey}")

            val ready = takeReady(pipAdConfig.adIdKey)
            if (ready != null) {
                present(activity, pipAdConfig, ready, adCallBack, onAdHidden)
            } else {
                pending = PendingShow(WeakReference(activity), pipAdConfig, adCallBack, onAdHidden)
                load(pipAdConfig)
            }
        }
    }

    /** Hides the picture-in-picture ad that is showing (and cancels one waiting to load). */
    fun hide() {
        onMain {
            cancelPending(null)
            hideCurrent()
        }
    }

    /** Hides the ad only if it (or the show waiting to load) belongs to [pipAdConfig]'s placement. */
    fun hide(pipAdConfig: PipAdConfig) {
        onMain {
            if (pending?.config?.placementKey == pipAdConfig.placementKey) cancelPending(null)
            if (showing?.config?.placementKey == pipAdConfig.placementKey) hideCurrent()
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
    private fun blockReason(config: PipAdConfig): String? = when {
        AdKit.initializer.getDisableAds() -> "ads are disabled in app class"
        !firebaseBoolean("${config.placementKey}_isAdEnable", false) ->
            "${config.placementKey} is disabled from remote config"

        AdKit.adKitPref.isAppPurchased -> "app is purchased"
        !AdKit.internetController.isConnected -> "no internet connection"
        else -> null
    }

    private fun hasReadyAd(key: String) = readyAds[key].orEmpty().any { !it.isExpired() }

    private fun takeReady(key: String): ReadyPipAd? {
        val queue = readyAds[key] ?: return null
        while (queue.isNotEmpty()) {
            val next = queue.removeFirst()
            if (!next.isExpired()) return next
            next.ad.destroy()
        }
        return null
    }

    private fun load(config: PipAdConfig) {
        val key = config.adIdKey
        if (key in loading) return

        val id = AdKit.pipAdIdManager.getNextPipAdId(key)
        if (id.isNullOrEmpty()) {
            onLoadFailed(key, "no picture-in-picture ad unit id for $key")
            return
        }

        loading += key
        Log.d(TAG, "$key load")
        try {
            PictureInPictureAd.load(
                PictureInPictureAdRequest.Builder(id).build(),
                object : AdLoadCallback<PictureInPictureAd> {
                    override fun onAdLoaded(ad: PictureInPictureAd) {
                        mainHandler.post {
                            loading -= key
                            Log.d(TAG, "$key loaded")
                            onLoaded(key, ReadyPipAd(ad, id, System.currentTimeMillis()))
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

    // Shows the ad if a show is waiting for this ad ID key and its activity is still there; keeps it otherwise
    private fun onLoaded(key: String, ready: ReadyPipAd) {
        val waiting = pending?.takeIf { it.config.adIdKey == key }
        val activity = waiting?.activity?.get()
        if (waiting != null) pending = null
        if (waiting != null && activity != null && !activity.isFinishing && !activity.isDestroyed) {
            present(activity, waiting.config, ready, waiting.adCallBack, waiting.onAdHidden)
        } else {
            waiting?.adCallBack?.onAdFailed("${waiting.config.placementKey}: screen was closed before the ad loaded")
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
        config: PipAdConfig,
        ready: ReadyPipAd,
        adCallBack: AdCallBack?,
        onAdHidden: (() -> Unit)?,
    ) {
        val ad = ready.ad
        ad.adEventCallback = object : PictureInPictureAdEventCallback {
            override fun onAdShown() {
                Log.d(TAG, "${config.placementKey} shown")
            }

            override fun onAdImpression() {
                mainHandler.post {
                    postAdImpression("PictureInPicture")
                    if (showing?.ad === ad) adCallBack?.onAdShow()
                }
            }

            override fun onAdClicked() {
                mainHandler.post {
                    if (showing?.ad === ad) adCallBack?.onAdClick()
                }
            }

            override fun onAdPaid(value: AdValue) {
                revenueListener(ready.adUnitId, value, "PictureInPicture")
            }

            // hide(), the user closing it, or the SDK dismissing it with its screen
            override fun onAdHidden() {
                mainHandler.post {
                    Log.d(TAG, "${config.placementKey} hidden")
                    finish(ad)
                }
            }

            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                mainHandler.post {
                    if (showing?.ad === ad) adCallBack?.onAdFailed(
                        "${config.placementKey} failed to show: ${fullScreenContentError.message}"
                    )
                    finish(ad)
                }
            }
        }

        val position = firebaseString("${config.placementKey}_pipPosition", "")
            .let { remote -> PipAdPosition.entries.firstOrNull { it.name.equals(remote, ignoreCase = true) } }
            ?: config.position
        val options = PictureInPictureAdOptions.Builder()
            .setPosition(position.toSdk())
            .setPresentationScope(
                if (config.scope == PipAdScope.APPLICATION) PictureInPictureAdPresentationScope.APPLICATION
                else PictureInPictureAdPresentationScope.SCREEN
            )
            .build()

        // SCREEN scope: hide (and destroy) the ad with its activity
        val removeObserver = if (config.scope == PipAdScope.SCREEN) observeDestroy(activity, ad) else ({})
        showing = Showing(ad, config, adCallBack, onAdHidden, removeObserver)
        try {
            Log.d(TAG, "${config.placementKey} show ($position, ${config.scope})")
            ad.show(activity, options)
        } catch (e: Exception) {
            finish(ad)
            adCallBack?.onAdFailed("${config.placementKey} could not be shown: ${e.message}")
        }
    }

    private fun observeDestroy(activity: Activity, ad: PictureInPictureAd): () -> Unit {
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

    // Ad is gone from the screen: destroy it, and load the next one if Remote Config asks for it
    private fun finish(ad: PictureInPictureAd) {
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

    private fun PipAdPosition.toSdk() = when (this) {
        PipAdPosition.DEFAULT -> PictureInPictureAdPosition.DEFAULT
        PipAdPosition.BOTTOM_RIGHT -> PictureInPictureAdPosition.BOTTOM_RIGHT
        PipAdPosition.BOTTOM_LEFT -> PictureInPictureAdPosition.BOTTOM_LEFT
        PipAdPosition.TOP_LEFT -> PictureInPictureAdPosition.TOP_LEFT
        PipAdPosition.TOP_RIGHT -> PictureInPictureAdPosition.TOP_RIGHT
    }

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }
}
