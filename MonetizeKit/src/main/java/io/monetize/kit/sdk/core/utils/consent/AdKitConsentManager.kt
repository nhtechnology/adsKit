package io.monetize.kit.sdk.core.utils.consent


import android.app.Activity
import android.app.Application
import android.content.Context
import android.util.Log
import com.fyber.inneractive.sdk.external.InneractiveAdManager
import com.google.ads.mediation.pangle.PangleMediationAdapter
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.mbridge.msdk.MBridgeConstans
import com.mbridge.msdk.out.MBridgeSDKFactory
import com.vungle.ads.VunglePrivacySettings
import io.monetize.kit.sdk.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import sg.bigo.ads.BigoAdSdk
import sg.bigo.ads.ConsentOptions


class AdKitConsentManager private constructor(
    private val context: Context,
    private val isDebug: Boolean
) {
    private val coroutineScope by lazy {
        CoroutineScope(Dispatchers.IO)
    }
    private val consentInformation: ConsentInformation =
        UserMessagingPlatform.getConsentInformation(context)

    private val _googleConsent: Channel<Boolean> = Channel()
    val googleConsent = _googleConsent.receiveAsFlow()
    val canRequestAds: Boolean
        get() = consentInformation.canRequestAds()
    private var isRequestingConsent = false


    companion object {
        @Volatile
        private var instance: AdKitConsentManager? = null


        internal fun getInstance(
            context: Application,
            isDebug: Boolean
        ): AdKitConsentManager {
            return instance ?: synchronized(this) {
                instance ?: AdKitConsentManager(
                    context.applicationContext,
                    isDebug
                ).also { instance = it }
            }
        }
    }

    fun gatherConsent(activity: Activity) {

        if (isRequestingConsent) {
            return
        }
        isRequestingConsent = true
        try {
            val params: ConsentRequestParameters = if (isDebug) {
                val debugSettings = ConsentDebugSettings.Builder(activity)
                    .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                    .addTestDeviceHashedId("D97E2BEE2805D0B18F4DDBF407B7B23F").build()
                ConsentRequestParameters.Builder().setConsentDebugSettings(debugSettings).build()
            } else {
                ConsentRequestParameters.Builder().build()
            }
            consentInformation.requestConsentInfoUpdate(activity, params, {
                if (!activity.isDestroyed && !activity.isFinishing) {
                    try {
                        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                            onConsent(activity)
                        }
                    } catch (_: Exception) {
                        onConsent(activity)
                    }
                }
            }, { error ->
                error.message
                onConsent(activity)
            })
        } catch (_: Exception) {
            onConsent(activity)
        }
    }

    // canRequestAds is true even when an EEA user declines, so read the actual
    // TCF purpose 1 (store/access information) consent written by UMP
    private fun hasGdprConsent(): Boolean {
        val prefs = context.getSharedPreferences(
            "${context.packageName}_preferences",
            Context.MODE_PRIVATE
        )
        val gdprApplies = prefs.getInt("IABTCF_gdprApplies", 0) == 1
        if (!gdprApplies) return true
        return prefs.getString("IABTCF_PurposeConsents", "")?.firstOrNull() == '1'
    }

    fun onConsent(activity: Activity){
        try {
            val hasConsent = hasGdprConsent()
            MBridgeSDKFactory.getMBridgeSDK().apply {
                setConsentStatus(
                    activity,
                    if (hasConsent) {
                        MBridgeConstans.IS_SWITCH_ON
                    } else {
                        MBridgeConstans.IS_SWITCH_OFF
                    }
                )
            }
//            PangleMediationAdapter.setGDPRConsent(if (hasConsent) 1 else 0)
            PangleMediationAdapter.setPAConsent(if (hasConsent) 1 else 0)
            VunglePrivacySettings.setGDPRStatus(hasConsent, "v1.0.0")
            VunglePrivacySettings.setCCPAStatus(hasConsent)
            BigoAdSdk.setUserConsent(context, ConsentOptions.GDPR, hasConsent)
            BigoAdSdk.setUserConsent(context, ConsentOptions.CCPA, hasConsent)
            InneractiveAdManager.setUSPrivacyString(if (hasConsent) "1YNN" else "1YYN")

            callConsent()
        } catch (e: Exception){
            callConsent()
        }

    }

    private fun callConsent() {
        isRequestingConsent = false
        coroutineScope.launch {
            _googleConsent.send(true)
        }
    }
}