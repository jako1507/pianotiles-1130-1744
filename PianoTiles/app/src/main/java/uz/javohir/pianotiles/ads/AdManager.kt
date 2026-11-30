package uz.javohir.pianotiles.ads

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * Debug builds use Google's official TEST ad unit (safe while developing).
 * Release builds use your real AdMob interstitial ad unit.
 */
class AdManager(private val context: Context) {
    companion object {
        private const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
        private const val PRODUCTION_INTERSTITIAL_ID = "ca-app-pub-8358059671154518/8497250656"
    }

    private var interstitial: InterstitialAd? = null
    private var loading: Boolean = false

    private val adUnitId: String
        get() {
            val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            return if (debuggable) TEST_INTERSTITIAL_ID else PRODUCTION_INTERSTITIAL_ID
        }

    fun initialize() {
        MobileAds.initialize(context) { }
        load()
    }

    fun load() {
        if (loading || interstitial != null) return
        loading = true
        InterstitialAd.load(
            context,
            adUnitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                    loading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitial = null
                    loading = false
                }
            }
        )
    }

    fun show(activity: Activity, onFinished: () -> Unit) {
        val ad = interstitial
        if (ad == null) {
            load()
            onFinished()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitial = null
                load()
                onFinished()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitial = null
                load()
                onFinished()
            }
        }
        ad.show(activity)
    }
}
