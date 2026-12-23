package io.monetize.kit.sdk.presentation.ui.swipeable

import android.app.Activity
import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout
import io.monetize.kit.sdk.ads.swipeable.SwipeableInterViewController
import io.monetize.kit.sdk.core.utils.adtype.SwipeableInterConfig
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack

/**
 * XML version of a swipeable interstitial ad page, for a ViewPager2 / RecyclerView page.
 * Call [loadAd] when the page is bound and [destroyAd] when it is recycled or the screen closes.
 */
class AdKitSwipeableInterstitialViewXml @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private var controller: SwipeableInterViewController? = null

    /**
     * @param onAdReady called when the ad is on screen, with the screen hold in seconds (0 = none).
     */
    fun loadAd(
        activity: Activity,
        swipeableInterConfig: SwipeableInterConfig,
        adCallBack: AdCallBack? = null,
        onAdReady: ((screenHoldSeconds: Int) -> Unit)? = null,
    ) {
        controller?.destroy()
        controller = SwipeableInterViewController().also {
            it.load(activity, this, swipeableInterConfig, adCallBack, onAdReady)
        }
    }

    fun destroyAd() {
        controller?.destroy()
        controller = null
    }
}
