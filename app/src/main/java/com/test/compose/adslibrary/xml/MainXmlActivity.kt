package com.test.compose.adslibrary.xml

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.test.compose.adslibrary.AppClass
import com.test.compose.adslibrary.AppClass.Companion.appContext
import com.test.compose.adslibrary.R
import com.test.compose.adslibrary.databinding.ActivityMainXmlBinding
import io.monetize.kit.sdk.core.utils.adtype.BannerControllerConfig
import io.monetize.kit.sdk.core.utils.adtype.NativeControllerConfig
import io.monetize.kit.sdk.core.utils.adtype.PipAdConfig
import io.monetize.kit.sdk.core.utils.adtype.SqueezebackAdConfig
import io.monetize.kit.sdk.core.utils.init.AdKit
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import androidx.core.graphics.drawable.toDrawable
import com.test.compose.adslibrary.ui.base.BaseXmlActivity
import com.test.compose.adslibrary.ui.base.setupEdgeToEdge
import com.test.compose.adslibrary.xml.swipeable.SwipeableInterXmlActivity
import io.monetize.kit.sdk.core.utils.adtype.PipAdScope
import io.monetize.kit.sdk.presentation.ui.banner.AdKitBannerAdViewXml
import io.monetize.kit.sdk.presentation.ui.native_ad.AdKitNativeAdViewXml

class MainXmlActivity : BaseXmlActivity() {

    private lateinit var binding: ActivityMainXmlBinding


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainXmlBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.setupEdgeToEdge()

        (appContext as AppClass).initializeAppClass()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    onBackPress()
                }
            })


        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this@MainXmlActivity, SettingsXmlActivity::class.java))
        }

        binding.btnSwipeableInter.setOnClickListener {
            startActivity(Intent(this@MainXmlActivity, SwipeableInterXmlActivity::class.java))
        }

        // Picture-in-picture: floats over this screen (SCREEN scope), hidden automatically when it is destroyed
        binding.btnPipAd.setOnClickListener {
            if (AdKit.pipAdHelper.isShowing) {
                AdKit.pipAdHelper.hide()
                binding.btnPipAd.text = "Show Picture-in-Picture Ad"
            } else {
                AdKit.pipAdHelper.show(
                    this@MainXmlActivity,
                    PipAdConfig(placementKey = "pip_ad", scope = PipAdScope.APPLICATION),
                    object : AdCallBack {
                        override fun onAdFailed(reason: String) {
                            binding.btnPipAd.text = "Show Picture-in-Picture Ad"
                        }

                        override fun onAdShow() {}

                        override fun onAdClick() {}
                    },
                    // Hidden, or closed by the user with its X
                    onAdHidden = { binding.btnPipAd.text = "Show Picture-in-Picture Ad" }
                )
                binding.btnPipAd.text = "Hide Picture-in-Picture Ad"
            }
        }

        // Squeezeback: shrinks this screen's content and shows a native ad around it (SCREEN scope, portrait only)
        binding.btnSqueezebackAd.setOnClickListener {
            if (AdKit.squeezebackAdHelper.isShowing) {
                AdKit.squeezebackAdHelper.hide()
                binding.btnSqueezebackAd.text = "Show Squeezeback Ad"
            } else {
                AdKit.squeezebackAdHelper.show(
                    this@MainXmlActivity,
                    SqueezebackAdConfig(placementKey = "squeezeback_ad"),
                    object : AdCallBack {
                        override fun onAdFailed(reason: String) {
                            binding.btnSqueezebackAd.text = "Show Squeezeback Ad"
                        }

                        override fun onAdShow() {}

                        override fun onAdClick() {}
                    },
                    // Hidden, or closed by the user
                    onAdHidden = { binding.btnSqueezebackAd.text = "Show Squeezeback Ad" }
                )
                binding.btnSqueezebackAd.text = "Hide Squeezeback Ad"
            }
        }

        binding.adFrameNative.loadNative(
            this@MainXmlActivity,
            this,
            nativeControllerConfig = NativeControllerConfig(
                placementKey = "large_native",
                adIdKey = "large_native",
            ),
            adCallBack = object : AdCallBack {
                override fun onAdFailed(reason: String) {

                }

                override fun onAdShow() {

                }

                override fun onAdClick() {
                }

            }
        )

        binding.adFrame.loadBanner(
            this@MainXmlActivity,
            owner = this,
            bannerControllerConfig = BannerControllerConfig(
                placementKey = "large_anchored_banner",
                adIdKey = "large_anchored_banner",
            ), adCallBack = object : AdCallBack {
                override fun onAdFailed(reason: String) {

                }

                override fun onAdShow() {

                }

                override fun onAdClick() {
                }

            }
        )

    }

    fun onBackPress(){
        val dialogView = LayoutInflater.from(this)
            .inflate(R.layout.dialog_custom, null)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())

        val btnOk = dialogView.findViewById<Button>(R.id.btnOk)
        val btnCancel = dialogView.findViewById<Button>(R.id.btnCancel)
        val native_ad = dialogView.findViewById<AdKitNativeAdViewXml>(R.id.native_ad)
        native_ad.loadNative(
            this@MainXmlActivity,
            this,
            nativeControllerConfig = NativeControllerConfig(
                "exit_native",
                "exit_native",
            ),

        )
        val banner_ad = dialogView.findViewById<AdKitBannerAdViewXml>(R.id.banner_ad)
        banner_ad.loadBanner(
            this@MainXmlActivity,
            this,
            bannerControllerConfig = BannerControllerConfig(
                placementKey = "exit_banner",
                adIdKey = "banner_common"
            ),

        )

        dialog.setOnDismissListener {
            native_ad.destroyNativeAd()
            banner_ad.destroyBannerAd()
        }


        btnOk.setOnClickListener {
            dialog.dismiss()
            finish()
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
}