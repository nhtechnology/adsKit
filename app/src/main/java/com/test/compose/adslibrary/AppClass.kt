package com.test.compose.adslibrary

import android.app.Activity
import android.app.Application
import android.app.Application.ActivityLifecycleCallbacks
import android.content.Context
import android.os.Bundle
import android.util.Log
import com.test.compose.adslibrary.navigation.AppRoute
import io.monetize.kit.sdk.ads.open.OpenAdListener
import io.monetize.kit.sdk.core.utils.adtype.BannerAdType
import io.monetize.kit.sdk.core.utils.adtype.NativeAdType
import io.monetize.kit.sdk.core.utils.adtype.PipAdPosition
import io.monetize.kit.sdk.core.utils.init.AdKit
import io.monetize.kit.sdk.data.impl.RevenueCatBuilder


var LIFE_TIME_ID = "one_time"
//var REMOVE_ADS_ID = "remove_ads"
//var FEATURE_1 = "unlockphotos"
//var FEATURE_2 = "duplicate_scan"
//var FEATURE_3 = "unlockall"


//var FEATURE_1 = "weekly_with_free_trail"
//var FEATURE_2 = "weekly_without_free_trail"
//var FEATURE_3 = "weekly_with_paid_trail"

var REMOVE_ADS_ID = "remove_ads:remove-ads"
var FEATURE_1 = "unlockphotos:unlockphotos"
var FEATURE_2 = "duplicate_scan:duplicate-scan-unllock"
var FEATURE_3 = "unlockall:unlock-all"

//var REMOVE_ADS_ID = "remove_ads:remove-ads"
//var FEATURE_1 = "weekly_with_free_trail:weekly-with-free-trail"
//var FEATURE_2 = "weekly_without_free_trail:weekly-without-free-trail"
//var FEATURE_3 = "weekly_with_paid_trail:weekly-with-paid-trail"

class AppClass : Application(), ActivityLifecycleCallbacks {


    companion object {
        var appContext: Context? = null
    }

    override fun onCreate() {
        super.onCreate()
        appContext = this
        AdKit.init(
            isDebug = true,
            appFlyerSdkKey = "",
            postRevenueOnFireBase = true,
            context = this,
            admobId = getString(R.string.app_id),
            openAdId = "/21775744923/example/app-open",
            mapOfInterIds = mapOf(
                "splash_inter" to "/21775744923/example/interstitial",
                "splash_open_ad" to "/21775744923/example/app-open",

                "inter_common" to listOf(
                    "/21775744923/example/interstitial",
                    "/21775744923/example/interstitial",
                    "/21775744923/example/interstitial"
                )
            ),
            mapOfRewardIds = mapOf(
                "reward_main" to "/21775744923/example/rewarded",
                "reward_common" to "/21775744923/example/rewarded"
            ),
            mapOfNativeIds = mapOf(
                "large_native" to "/21775744923/example/native",
                "small_native_media_view" to "/21775744923/example/native",
                "small_native" to "/21775744923/example/native",
                "small_native_mini" to "/21775744923/example/native",
                "full_native" to "/21775744923/example/native",

                "native_common" to listOf(
                    "/21775744923/example/native",
                ),
            ),
            mapOfBannerIds = mapOf(
                "bottom_banner_collapsable" to "ca-app-pub-3940256099942544/9214589741",
                "top_banner_collapsable" to "ca-app-pub-3940256099942544/9214589741",
                "adaptive_banner" to "ca-app-pub-3940256099942544/9214589741",
                "large_banner" to "ca-app-pub-3940256099942544/9214589741",
                "med_rec_banner" to "ca-app-pub-3940256099942544/9214589741",
                "large_anchored_banner" to "ca-app-pub-3940256099942544/9214589741",
                "banner_common" to "ca-app-pub-3940256099942544/9214589741",
            ),
            mapOfSwipeableInterIds = mapOf(
                "swipeable_inter" to "ca-app-pub-3940256099942544/3763914985",
            ),
            mapOfPipAdIds = mapOf(
                "pip_ad" to "ca-app-pub-3940256099942544/9657123429",
            ),
            mapOfSqueezebackAdIds = mapOf(
                "squeezeback_ad" to "ca-app-pub-3940256099942544/9983381271", // native test ID
            ),
            defaultRemoteConfigBuilder = {

                bool("OPEN_AD_ENABLE", true)
                bool("splash_inter_isAdOpenAd", false)
                bool("IS_OPEN_AD_INSTANT", false)
                bool("INTER_LOADING_ENABLE", false)
                bool("SPLASH_INTER_LOADING_ENABLE", true)
                bool("OPEN_AD_LOADING_ENABLE", true)
                bool("swipeable_inter_loadNewAd", false)
                bool("pip_ad_loadNewAd", false)
                bool("squeezeback_ad_loadNewAd", false)
                long("OPEN_AD_INSTANT_TIME", 8)
                long("INTER_INSTANT_TIME", 8)
                long("splash_time", 16)

                //native ads
                native("large_native") {
                    enable(true)
                    ctaColor("#FF0000")
                    adType(NativeAdType.LARGE_NATIVE)
                }
                native("small_native_media_view") {
                    enable(true)
                    adType(NativeAdType.SMALL_NATIVE_MEDIA_VIEW)
                }
                native("small_native") {
                    enable(true)
                    adType(NativeAdType.SMALL_NATIVE)
                }
                native("small_native_mini") {
                    enable(true)
                    adType(NativeAdType.SMALL_NATIVE_MINI)
                }
                native("full_native") {
                    enable(true)
                    adType(NativeAdType.FULL_NATIVE)
                }



                native("exit_native") {
                    enable(true)
                    adType(NativeAdType.SMALL_NATIVE_MINI)
                }
                native("subscription_native") {
                    enable(true)
                    ctaColor("")
                    bgColor("")
                    adType(NativeAdType.SMALL_NATIVE)
                }


                //inter or reward ads
                fullScreen("splash_inter") {
                    enable(true)
                }

                fullScreen("inter_instant_with_counter") {
                    enable(true)
                    instantInter(true)
                }

                fullScreen("inter_preload_with_counter") {
                    enable(true)
                }
                fullScreen("inter_instant") {
                    enable(true)
                    instantInter(true)
                }
                fullScreen("inter_preload") {
                    enable(true)
                }
                fullScreen("reward_ad") {
                    enable(true)
                    instantReward(true)
                }

                //Swipeable interstitial ads
                swipeableInterstitial("swipeable_inter") {
                    enable(true)
                    screenHold(false)
                    maxScreenHold(5)
                }

                //Picture-in-picture ads
                pictureInPicture("pip_ad") {
                    enable(true)
                    position(PipAdPosition.BOTTOM_LEFT) // set only to override PipAdConfig.position from Remote Config
                }

                //Squeezeback ads
                squeezeback("squeezeback_ad") {
                    enable(true)
                }

                //Banner Ads

                banner(placementKey = "exit_banner") {
                    enable(true)
                    bannerType(BannerAdType.ADAPTIVE_BANNER)
                }

                banner(placementKey = "bottom_banner_collapsable") {
                    enable(true)
                    bannerType(BannerAdType.BOTTOM_COLLAPSIBLE_BANNER)
                }

                banner(placementKey = "top_banner_collapsable") {
                    enable(true)
                    bannerType(BannerAdType.TOP_COLLAPSIBLE_BANNER)
                }
                banner(placementKey = "adaptive_banner") {
                    enable(true)
                    bannerType(BannerAdType.ADAPTIVE_BANNER)
                }
                banner(placementKey = "large_banner") {
                    enable(true)
                    bannerType(BannerAdType.LARGE_BANNER)
                }
                banner(placementKey = "med_rec_banner") {
                    enable(true)
                    bannerType(BannerAdType.MEDIUM_RECTANGLE_BANNER)
                }
                banner(placementKey = "large_anchored_banner") {
                    enable(true)
                    bannerType(BannerAdType.LARGE_ANCHORED_ADAPTIVE_BANNER)
                }
                banner(placementKey = "premium_banner") {
                    enable(true)
                    bannerType(BannerAdType.ADAPTIVE_BANNER)
                }


//                overAllNativeColor("#964B00", "#FF03DAC5")
            },
            onDefaultConfigGenerated = { defaultConfigs ->
                Log.d("opoppp", "onDefaultConfigGenerated: $defaultConfigs")
            },
            revenueCatBuilder = RevenueCatBuilder(
                revenueCatKey = "goog_uGnCSFTTAMJNpLlYoGCCQMNsVNd",
                offeringKey = "default_offerings"
            ),
//            revenueCatKey = "goog_uGnCSFTTAMJNpLlYoGCCQMNsVNd",
//            revenueCatKey = "goog_xsumKcnLzLWUCzkJuTQyZIfRPeJ",
//            revenueCatKey = "",
            onInitSdk = {

                AdKit.openAdManager.setOpenAdListeners(object : OpenAdListener {
                    override fun onAdShow() {
                        Log.d("opoppp", "onAdShow: ")
                    }

                    override fun onAdLoaded() {
                        Log.d("opoppp", "onAdLoaded: ")
                    }

                    override fun onAdDismissed() {
                        Log.d("opoppp", "onAdDismissed: ")

                    }

                    override fun onAdFailed(error: String) {
                        Log.d("opoppp", "onAdFailed: $error")
                    }

                })

                AdKit.initializer.disableAds(false)
                AdKit.analytics.showToast(false)
//                AdKit.nativeCustomLayoutHelper.setNativeCustomLayouts(
//                    largeNativeLayout = R.layout.large_native_layout_custom,
//                    smallNativeLayout = R.layout.small_native_layout_custom,
//                    smallNativeMediaViewLayout = R.layout.large_native_right_jazz_custom,
//                )

                AdKit.openAdManager.excludeNavigationRoutesFromOpenAd(
                    AppRoute.SplashRoute.route,
                    AppRoute.SubscriptionRoute.route
                )
            })
    }

    fun initializeAppClass() {
        try {
            registerActivityLifecycleCallbacks(this)
        } catch (_: Exception) {
        }
    }


    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

    override fun onActivityStarted(activity: Activity) {
        handleCurrentActivity(activity)
    }


    private fun handleCurrentActivity(activity: Activity) {
        AdKit.interHelper.setAppInPause(false)
        AdKit.openAdManager.setActivity(activity)
    }

    override fun onActivityResumed(activity: Activity) {
        handleCurrentActivity(activity)
    }

    override fun onActivityStopped(activity: Activity) {}
    override fun onActivityPaused(activity: Activity) {
        AdKit.interHelper.setAppInPause(true)
    }

    override fun onActivitySaveInstanceState(activity: Activity, bundle: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {

        AdKit.openAdManager.setActivity(null)
        AdKit.interHelper.setAppInPause(false)
    }
}
