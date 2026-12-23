package com.test.compose.adslibrary.xml.swipeable

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.test.compose.adslibrary.R
import com.test.compose.adslibrary.databinding.ActivitySwipeableInterXmlBinding
import com.test.compose.adslibrary.ui.base.BaseXmlActivity
import com.test.compose.adslibrary.ui.base.setupEdgeToEdge
import io.monetize.kit.sdk.core.utils.adtype.SwipeableInterConfig
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import io.monetize.kit.sdk.core.utils.init.AdKit
import io.monetize.kit.sdk.presentation.ui.swipeable.AdKitSwipeableInterstitialViewXml

private const val PAGE_COUNT = 40

// Every 4th page is an ad page
private const val AD_EVERY = 4

private val swipeableConfig = SwipeableInterConfig(
    placementKey = "swipeable_inter",
    adIdKey = "swipeable_inter"
)

private val pageColors = intArrayOf(
    0xFF2E2F6E.toInt(), 0xFF1B5E20.toInt(), 0xFF6A1B9A.toInt(), 0xFFBF360C.toInt()
)

private fun isAdPage(page: Int) = page % AD_EVERY == AD_EVERY - 1

/**
 * XML demo of swipeable interstitial ads: a vertical ViewPager2 feed where every 4th page is an ad.
 * Same behaviour as the Compose SwipeableInterScreen.
 */
class SwipeableInterXmlActivity : BaseXmlActivity() {

    private lateinit var binding: ActivitySwipeableInterXmlBinding
    private lateinit var adapter: FeedAdapter

    private val handler = Handler(Looper.getMainLooper())

    // Screen hold (seconds) reported by each ad page, pages whose ad failed, and pages already held
    private val holdByPage = mutableMapOf<Int, Int>()
    private val failedPages = mutableMapOf<Int, String>()
    private val heldPages = mutableSetOf<Int>()

    private var settledPage = 0
    private var secondsLeft = 0

    private val countdown = object : Runnable {
        override fun run() {
            if (secondsLeft <= 0) {
                endHold()
                return
            }
            binding.tvHold.text = "⏳  Swipe in ${secondsLeft}s"
            secondsLeft--
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySwipeableInterXmlBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.setupEdgeToEdge()

        // Have the first ad ready before the user reaches the first ad page
        AdKit.swipeableInterHelper.preload(swipeableConfig)

        adapter = FeedAdapter()
        binding.pager.adapter = adapter
        // Binds the next page early, so an ad page has its ad before it is reached
        binding.pager.offscreenPageLimit = 1
        // Recommended by Google: avoids black flashes from video ads at the feed edges
        (binding.pager.getChildAt(0) as? RecyclerView)?.overScrollMode = View.OVER_SCROLL_NEVER

        binding.pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageScrollStateChanged(state: Int) {
                // Start the hold only once the pager has settled on the ad page, never mid-swipe
                if (state == ViewPager2.SCROLL_STATE_IDLE) {
                    settledPage = binding.pager.currentItem
                    maybeStartHold()
                }
            }
        })
    }

    private fun onAdReady(page: Int, holdSeconds: Int) {
        holdByPage[page] = holdSeconds
        maybeStartHold()
    }

    private fun maybeStartHold() {
        var hold = holdByPage[settledPage] ?: 0
        if (hold <= 0 || settledPage in heldPages || secondsLeft > 0) return
        if (binding.pager.scrollState != ViewPager2.SCROLL_STATE_IDLE) return
        heldPages += settledPage
        binding.pager.isUserInputEnabled = false
        binding.tvHold.visibility = View.VISIBLE
        secondsLeft = hold
        handler.post(countdown)
    }

    private fun endHold() {
        handler.removeCallbacks(countdown)
        secondsLeft = 0
        binding.tvHold.visibility = View.GONE
        binding.pager.isUserInputEnabled = true
    }

    override fun onDestroy() {
        handler.removeCallbacks(countdown)
        adapter.destroyAll()
        super.onDestroy()
    }

    private inner class FeedAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        private val boundAdHolders = mutableSetOf<AdHolder>()

        override fun getItemCount() = PAGE_COUNT

        override fun getItemViewType(position: Int) =
            if (isAdPage(position)) TYPE_AD else TYPE_CONTENT

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return if (viewType == TYPE_AD) {
                AdHolder(inflater.inflate(R.layout.item_swipeable_ad, parent, false))
            } else {
                ContentHolder(inflater.inflate(R.layout.item_swipeable_content, parent, false))
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (holder) {
                is ContentHolder -> holder.bind(position)
                is AdHolder -> {
                    boundAdHolders += holder
                    holder.bind(position)
                }
            }
        }

        override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
            if (holder is AdHolder) {
                holder.adView.destroyAd()
                boundAdHolders -= holder
            }
        }

        fun destroyAll() {
            boundAdHolders.forEach { it.adView.destroyAd() }
            boundAdHolders.clear()
        }
    }

    private class ContentHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val text: TextView = view.findViewById(R.id.tvContent)

        fun bind(page: Int) {
            text.setBackgroundColor(pageColors[page % pageColors.size])
            text.text = "${page + 1}\nContent page\n\n👆  Swipe up"
        }
    }

    private inner class AdHolder(view: View) : RecyclerView.ViewHolder(view) {
        val adView: AdKitSwipeableInterstitialViewXml = view.findViewById(R.id.swipeableAd)
        private val errorText: TextView = view.findViewById(R.id.tvAdError)

        fun bind(page: Int) {
            val error = failedPages[page]
            if (error != null) {
                showError(page, error)
                return
            }
            adView.visibility = View.VISIBLE
            errorText.visibility = View.GONE
            adView.loadAd(
                activity = this@SwipeableInterXmlActivity,
                swipeableInterConfig = swipeableConfig,
                adCallBack = object : AdCallBack {
                    override fun onAdFailed(reason: String) {
                        failedPages[page] = reason
                        // The holder may already show another page
                        if (bindingAdapterPosition == page) showError(page, reason)
                    }

                    override fun onAdShow() {}
                    override fun onAdClick() {}
                },
                onAdReady = { holdSeconds -> onAdReady(page, holdSeconds) }
            )
        }

        private fun showError(page: Int, error: String) {
            adView.destroyAd()
            adView.visibility = View.GONE
            errorText.visibility = View.VISIBLE
            errorText.setBackgroundColor(pageColors[page % pageColors.size])
            errorText.text = "Ad page ${page + 1}\nno ad: $error"
        }
    }

    private companion object {
        const val TYPE_CONTENT = 0
        const val TYPE_AD = 1
    }
}
