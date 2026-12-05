package com.esik.app.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

class AdManager(context: Context) {
    private val appContext = context.applicationContext
    private val consentInformation: ConsentInformation = UserMessagingPlatform.getConsentInformation(appContext)

    fun requestConsent(activity: Activity, onComplete: (Boolean, String?) -> Unit) {
        val parameters = ConsentRequestParameters.Builder().build()
        consentInformation.requestConsentInfoUpdate(
            activity,
            parameters,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (consentInformation.canRequestAds()) initializeAds(onComplete)
                    else onComplete(false, formError?.message ?: "Reklam rızası verilmedi veya reklam isteği uygun değil.")
                }
            },
            { requestError ->
                if (consentInformation.canRequestAds()) initializeAds(onComplete)
                else onComplete(false, requestError.message)
            }
        )
    }

    fun initializeAds(onComplete: (Boolean, String?) -> Unit = { _, _ -> }) {
        if (!consentInformation.canRequestAds()) {
            onComplete(false, "Reklam rızası henüz uygun değil.")
            return
        }
        MobileAds.initialize(appContext) { onComplete(true, null) }
    }

    fun createTestAdRequest(): AdRequest = AdRequest.Builder().build()

    companion object {
        const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
        const val TEST_NATIVE_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"
    }
}