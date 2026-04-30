package com.example.usageguard.ui.components

import android.util.Log
import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.usageguard.utils.ads.AdConfig
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * 🎯 UsageGuardBanner - بانر إعلاني قابل لإعادة الاستخدام
 * 
 * Features:
 * - يستخدم Test IDs في Debug تلقائياً
 * - بيدير الـ lifecycle بشكل صحيح (memory leak-free)
 * - بيعمل log للأحداث للـ debugging
 */
@Composable
fun UsageGuardBanner(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // لو الإعلانات معطلة، مفيش حاجة تظهر
    if (!AdConfig.isAdsEnabled()) return

    val adView = remember {
        AdView(context).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = AdConfig.getBannerUnitId(context)
            
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    Log.d(TAG, "✅ Banner ad loaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.e(TAG, "❌ Banner failed: ${error.message}")
                }

                override fun onAdImpression() {
                    Log.d(TAG, "👁️ Ad impression registered")
                }

                override fun onAdClicked() {
                    Log.d(TAG, "🖱️ Ad clicked")
                }
            }
        }
    }

    // Cleanup عند مغادرة الشاشة
    DisposableEffect(Unit) {
        onDispose {
            (adView.parent as? ViewGroup)?.removeView(adView)
            adView.destroy()
        }
    }

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        factory = {
            adView.apply {
                loadAd(AdRequest.Builder().build())
            }
        }
    )
}

private const val TAG = "UsageGuardBanner"