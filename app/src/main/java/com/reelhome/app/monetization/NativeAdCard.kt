package com.reelhome.app.monetization

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.reelhome.app.BuildConfig
import com.reelhome.app.designsystem.theme.CineCard

enum class NativePlacement(val unitId: String) {
    FEED(BuildConfig.AD_UNIT_NATIVE),
    DETAILS(BuildConfig.AD_UNIT_NATIVE_DETAILS),
    SEARCH(BuildConfig.AD_UNIT_NATIVE_SEARCH)
}

/**
 * A native ad between movie rows, clearly labelled "Sponsored". Renders
 * nothing if no ad loads, so the feed never shows an empty box.
 */
@Composable
fun NativeAdCard(modifier: Modifier = Modifier, placement: NativePlacement = NativePlacement.FEED) {
    if (placement.unitId.isBlank()) return
    androidx.compose.runtime.key(placement) { NativeContent(modifier, placement) }
}

@Composable
private fun NativeContent(modifier: Modifier, placement: NativePlacement) {
    val tag = if (placement == NativePlacement.FEED) "native" else "native ${placement.name.lowercase()}"
    val context = LocalContext.current
    var nativeAd by remember(context) { mutableStateOf<NativeAd?>(null) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var attempt by remember(context) { mutableStateOf(0) }
    var retry by remember(context) { mutableStateOf(false) }
    LaunchedEffect(retry) {
        if (!retry) return@LaunchedEffect
        kotlinx.coroutines.delay(60_000L)
        lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
        retry = false
        attempt++
    }
    DisposableEffect(context, attempt) {
        var destroyed = false
        val loader = AdLoader.Builder(context, placement.unitId)
            .forNativeAd { ad ->
                if (destroyed) ad.destroy() else {
                    nativeAd = ad
                    traceTestAd(context, "$tag loaded")
                }
            }
            .withAdListener(object : AdListener() {
                override fun onAdImpression() { traceTestAd(context, "$tag impression") }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    traceTestAd(context, "$tag failed ${error.code} ${adReason(error.message)}")
                    val adapterErrors = error.responseInfo?.adapterResponses.orEmpty()
                        .take(4).mapNotNull { it.adError }
                        .joinToString { "${it.code} ${adReason(it.message)}" }
                    traceTestAd(context, "$tag adapter errors [$adapterErrors]")
                    if (!destroyed && nativeAd == null) {
                        retry = retryNative(attempt, error.code)
                    }
                }
            })
            .withNativeAdOptions(NativeAdOptions.Builder().setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT).build())
            .build()
        traceTestAd(context, "$tag requested")
        loader.loadAd(AdRequest.Builder().build())
        onDispose {
            destroyed = true
            nativeAd?.destroy()
            nativeAd = null
        }
    }

    val ad = nativeAd ?: return
    AndroidView(
        factory = { ctx -> buildNativeAdView(ctx).also { bind(it, ad) } },
        onReset = null,
        onRelease = { it.destroy() },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CineCard)
    )
}

private const val TAG_HEADLINE = "headline"
private const val TAG_BODY = "body"
private const val TAG_ICON = "icon"
private const val TAG_CTA = "cta"

private fun Context.dp(value: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

private fun buildNativeAdView(context: Context): NativeAdView {
    val adView = NativeAdView(context)
    val root = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(context.dp(14), context.dp(12), context.dp(14), context.dp(14))
    }
    val label = TextView(context).apply {
        text = "Sponsored"
        setTextColor(Color.WHITE)
        textSize = 11f
        background = GradientDrawable().apply {
            cornerRadius = context.dp(6).toFloat()
            setColor(Color.parseColor("#FF515F"))
        }
        setPadding(context.dp(8), context.dp(2), context.dp(8), context.dp(2))
    }
    val row = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, context.dp(10), 0, 0)
    }
    val icon = ImageView(context).apply {
        tag = TAG_ICON
        layoutParams = LinearLayout.LayoutParams(context.dp(48), context.dp(48)).apply { marginEnd = context.dp(12) }
    }
    val texts = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }
    val headline = TextView(context).apply {
        tag = TAG_HEADLINE
        setTextColor(Color.WHITE)
        textSize = 16f
        maxLines = 2
    }
    val body = TextView(context).apply {
        tag = TAG_BODY
        setTextColor(Color.parseColor("#A3A3B2"))
        textSize = 13f
        maxLines = 2
    }
    val cta = Button(context).apply {
        tag = TAG_CTA
        setTextColor(Color.WHITE)
        isAllCaps = false
        background = GradientDrawable().apply {
            cornerRadius = context.dp(12).toFloat()
            setColor(Color.parseColor("#FF515F"))
        }
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.dp(44)).apply {
            topMargin = context.dp(12)
        }
    }
    texts.addView(headline)
    texts.addView(body)
    row.addView(icon)
    row.addView(texts)
    root.addView(label)
    val media = com.google.android.gms.ads.nativead.MediaView(context).apply {
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.dp(180)).apply {
            topMargin = context.dp(10)
        }
    }
    root.addView(media)
    root.addView(row)
    root.addView(cta)
    adView.addView(root)
    adView.mediaView = media
    adView.headlineView = headline
    adView.bodyView = body
    adView.iconView = icon
    adView.callToActionView = cta
    return adView
}

private fun bind(view: NativeAdView, ad: NativeAd) {
    (view.headlineView as? TextView)?.text = ad.headline
    (view.bodyView as? TextView)?.apply {
        text = ad.body
        visibility = if (ad.body.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
    }
    (view.iconView as? ImageView)?.apply {
        val drawable = ad.icon?.drawable
        setImageDrawable(drawable)
        visibility = if (drawable == null) android.view.View.GONE else android.view.View.VISIBLE
    }
    (view.callToActionView as? Button)?.apply {
        text = ad.callToAction
        visibility = if (ad.callToAction.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
    }
    view.mediaView?.apply {
        mediaContent = ad.mediaContent
        visibility = if (ad.mediaContent == null) android.view.View.GONE else android.view.View.VISIBLE
    }
    view.setNativeAd(ad)
}
