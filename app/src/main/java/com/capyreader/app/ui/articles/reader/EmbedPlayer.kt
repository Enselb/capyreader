package com.capyreader.app.ui.articles.reader

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.jocmp.mallet.EmbedProvider
import com.jocmp.mallet.LinearEmbed

private const val HEIGHT_BRIDGE = "CapyEmbed"

private const val MIN_POST_HEIGHT = 120f
private const val MAX_POST_HEIGHT = 2400f

/**
 * Plays a non-YouTube embed. Players with a fixed frame (Dailymotion, Vimeo, TikTok) load
 * in an iframe like [YoutubePlayer]. Posts (X, Instagram, Bluesky) load the provider's embed
 * page directly so its height can be read, and report it through [onContentHeight] in CSS px.
 */
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun EmbedPlayer(
    embed: LinearEmbed,
    onOpenLink: (url: String) -> Unit,
    onContentHeight: (height: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val fullscreen = remember { mutableStateOf<FullscreenVideo?>(null) }
    val openLink = rememberUpdatedState(onOpenLink)
    val reportHeight = rememberUpdatedState(onContentHeight)
    val aspectRatio = embed.provider.aspectRatio

    val webView = remember(embed.embedUrl) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            isVerticalScrollBarEnabled = false

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    if (aspectRatio == null) {
                        view.evaluateJavascript(MEASURE_SCRIPT, null)
                    }
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean {
                    // Let the embed load and redirect itself; links the reader taps open outside.
                    if (!request.isForMainFrame || !request.hasGesture()) {
                        return false
                    }

                    openExternally(context, request.url, openLink.value)

                    return true
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                    fullscreen.value = FullscreenVideo(view = view, callback = callback)
                }

                override fun onHideCustomView() {
                    fullscreen.value = null
                }
            }

            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )

            if (aspectRatio == null) {
                setBackgroundColor(Color.TRANSPARENT)

                addJavascriptInterface(
                    HeightBridge { height ->
                        post {
                            reportHeight.value(height.coerceIn(MIN_POST_HEIGHT, MAX_POST_HEIGHT))
                        }
                    },
                    HEIGHT_BRIDGE,
                )

                loadUrl(embed.embedUrl)
            } else {
                setBackgroundColor(Color.BLACK)

                loadDataWithBaseURL(
                    REFERRER_URL,
                    frameDocument(embed.embedUrl, aspectRatio),
                    "text/html",
                    "utf-8",
                    null,
                )
            }
        }
    }

    DisposableEffect(webView) {
        onDispose {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.destroy()
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier,
    )

    fullscreen.value?.let { video ->
        FullscreenCustomView(
            video = video,
            onDismissRequest = { video.callback.onCustomViewHidden() },
        )
    }
}

internal val EmbedProvider.displayName: String
    get() = when (this) {
        EmbedProvider.DAILYMOTION -> "Dailymotion"
        EmbedProvider.VIMEO -> "Vimeo"
        EmbedProvider.TIKTOK -> "TikTok"
        EmbedProvider.TWITTER -> "X"
        EmbedProvider.INSTAGRAM -> "Instagram"
        EmbedProvider.BLUESKY -> "Bluesky"
    }

private class HeightBridge(private val onHeight: (Float) -> Unit) {
    @JavascriptInterface
    fun onHeight(height: Float) {
        if (height.isFinite() && height > 0f) {
            onHeight.invoke(height)
        }
    }
}

// Measures the content rather than the document: scrollHeight never drops below
// the WebView's own height, so a post shorter than the placeholder would never shrink.
private val MEASURE_SCRIPT = """
    (function () {
      if (window.__capyMeasure) { return; }
      window.__capyMeasure = true;
      var last = 0;
      function measure() {
        var body = document.body;
        if (!body) { return; }
        var bottom = 0;
        for (var i = 0; i < body.children.length; i++) {
          bottom = Math.max(bottom, body.children[i].getBoundingClientRect().bottom);
        }
        var height = Math.ceil(bottom + window.scrollY);
        if (height > 0 && Math.abs(height - last) > 1) {
          last = height;
          $HEIGHT_BRIDGE.onHeight(height);
        }
      }
      new ResizeObserver(measure).observe(document.body);
      new MutationObserver(measure).observe(document.body, { childList: true, subtree: true, attributes: true });
      [250, 1000, 2500, 5000].forEach(function (delay) { setTimeout(measure, delay); });
      measure();
    })();
""".trimIndent()

// Same constraints as YoutubePlayer: a base URL so the player gets a Referer, and
// sizing off the viewport width because the WebView's containing block has no height.
private fun frameDocument(embedUrl: String, aspectRatio: Float): String {
    return """
        <!DOCTYPE html>
        <html>
          <head>
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <style>
              html, body { margin: 0; padding: 0; background: black; overflow: hidden }
              iframe { border: 0; display: block; width: 100vw; aspect-ratio: $aspectRatio }
            </style>
          </head>
          <body>
            <iframe
              src="$embedUrl"
              referrerpolicy="strict-origin-when-cross-origin"
              allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
              allowfullscreen></iframe>
          </body>
        </html>
    """.trimIndent()
}
