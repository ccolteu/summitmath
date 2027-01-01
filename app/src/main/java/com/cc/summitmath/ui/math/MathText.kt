package com.cc.summitmath.ui.math

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MathText(
    text: String,
    modifier: Modifier = Modifier,
    textSizeSp: Int = 16,
    textColor: String = "#1C2434",
    fontWeight: Int = 400,
) {
    val html = remember(text, textSizeSp, textColor, fontWeight) {
        wrapHtml(mathMarkupToHtml(text), textSizeSp, textColor, fontWeight)
    }
    val density = LocalDensity.current
    val cacheKey = remember(html) { html }
    val heightPx = remember(cacheKey) {
        mutableIntStateOf(
            MathHeightCache.get(cacheKey)
                ?: estimatedHeightPx(text, textSizeSp, density.density),
        )
    }

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(with(density) { heightPx.intValue.toDp().coerceAtLeast(24.dp) }),
        factory = { context ->
            MathWebView(context).apply {
                setBackgroundColor(AndroidColor.TRANSPARENT)
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                isClickable = false
                isLongClickable = false
                isFocusable = false
                isFocusableInTouchMode = false
                overScrollMode = View.OVER_SCROLL_NEVER
                isNestedScrollingEnabled = false
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = false
                settings.allowFileAccess = true
                settings.useWideViewPort = false
                settings.loadWithOverviewMode = false
                heightState = heightPx
                this.cacheKey = cacheKey
                addJavascriptInterface(MathHeightBridge(this), "SummitMath")
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String?) {
                        val mathView = view as MathWebView
                        val state = mathView.heightState ?: return
                        scheduleMathHeightMeasure(mathView, state, mathView.cacheKey)
                    }
                }
                addOnLayoutChangeListener { view, left, _, right, _, oldLeft, _, oldRight, _ ->
                    val width = right - left
                    val oldWidth = oldRight - oldLeft
                    if (width > 0 && width != oldWidth) {
                        val mathView = view as MathWebView
                        val state = mathView.heightState ?: return@addOnLayoutChangeListener
                        scheduleMathHeightMeasure(mathView, state, mathView.cacheKey)
                    }
                }
                tag = html
                loadHtml(html)
            }
        },
        update = { webView ->
            val mathView = webView
            mathView.heightState = heightPx
            mathView.cacheKey = cacheKey
            if (webView.tag != html) {
                webView.tag = html
                val cached = MathHeightCache.get(cacheKey)
                heightPx.intValue = cached ?: estimatedHeightPx(text, textSizeSp, density.density)
                mathView.loadHtml(html)
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.destroy()
        },
    )
}

private class MathHeightBridge(
    private val webView: MathWebView,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun report(cssHeight: Double) {
        mainHandler.post {
            val state = webView.heightState ?: return@post
            applyCssHeight(webView, cssHeight.toFloat(), state, webView.cacheKey)
        }
    }
}

private object MathHeightCache {
    private val heights = ConcurrentHashMap<String, Int>()

    fun get(key: String): Int? = heights[key]

    fun put(key: String, heightPx: Int) {
        if (heightPx > 0) heights[key] = heightPx
    }
}

private fun estimatedHeightPx(text: String, textSizeSp: Int, density: Float): Int {
    val paragraphs = text.split(Regex("\\n\\n+")).count { it.isNotBlank() }.coerceAtLeast(1)
    val explicitBreaks = text.count { it == '\n' }
    val wrappedLines = (text.length / 34).coerceAtLeast(1)
    val lines = (wrappedLines + explicitBreaks + paragraphs - 1).coerceAtLeast(1)
    val linePx = textSizeSp * density * 1.55f
    return (lines * linePx + 12f * density).toInt().coerceAtLeast((28f * density).toInt())
}

private fun scheduleMathHeightMeasure(
    view: WebView,
    heightPx: MutableIntState,
    cacheKey: String,
) {
    if (view.width <= 0) {
        view.post { scheduleMathHeightMeasure(view, heightPx, cacheKey) }
        return
    }
    val mathView = view as? MathWebView ?: return
    mathView.heightState = heightPx
    mathView.cacheKey = cacheKey
    val token = mathView.measureGeneration + 1
    mathView.measureGeneration = token
    val measure = Runnable {
        if (mathView.measureGeneration != token) return@Runnable
        val state = mathView.heightState ?: return@Runnable
        measureMathHeight(view, state, mathView.cacheKey)
    }
    view.post(measure)
    view.postDelayed(measure, 120)
}

private fun measureMathHeight(view: WebView, heightPx: MutableIntState, cacheKey: String) {
    if (view.width <= 0) return
    view.evaluateJavascript(
        """
        (function(){
          if (typeof reportHeight === 'function') return reportHeight();
          return 0;
        })();
        """.trimIndent(),
    ) { value ->
        val parsed = value.trim('"').toFloatOrNull()
        if (parsed != null && parsed > 0f) {
            applyCssHeight(view, parsed, heightPx, cacheKey)
        }
    }
}

private fun applyCssHeight(
    view: WebView,
    cssHeight: Float,
    heightPx: MutableIntState,
    cacheKey: String,
) {
    if (cssHeight <= 0f) return
    val next = (cssHeight * view.resources.displayMetrics.density).toInt() + 12
    if (next <= 0) return
    val current = heightPx.intValue
    if (abs(next - current) <= 2) {
        MathHeightCache.put(cacheKey, current)
        return
    }
    heightPx.intValue = next
    MathHeightCache.put(cacheKey, next)
}

fun containsMathMarkup(text: String): Boolean {
    return MATH_PATTERN.findAll(text).any { match ->
        val inner = match.groupValues[1].ifEmpty { match.groupValues[2] }
        !looksLikeCurrencySpan(inner)
    }
}

private fun looksLikeCurrencySpan(inner: String): Boolean {
    return CURRENCY_SPAN.matches(inner.trim())
}

fun mathMarkupToHtml(text: String): String {
    val placeholders = mutableListOf<String>()
    val protected = MATH_PATTERN.replace(text) { match ->
        val display = match.groupValues[1]
        val inline = match.groupValues[2]
        val html = if (display.isNotEmpty()) {
            "<div class=\"display\">\\[${escapeHtml(display)}\\]</div>"
        } else {
            "\\(${escapeHtml(inline)}\\)"
        }
        placeholders += html
        "@@MATH${placeholders.lastIndex}@@"
    }

    val escaped = protected
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    val withMath = Regex("@@MATH(\\d+)@@").replace(escaped) { match ->
        placeholders[match.groupValues[1].toInt()]
    }

    return withMath
        .replace(Regex("\\*\\*(.+?)\\*\\*"), "<strong>$1</strong>")
        .split(Regex("\\n\\n+"))
        .filter { it.isNotBlank() }
        .joinToString("") { "<p>${it.replace("\n", "<br/>")}</p>" }
}

private fun escapeHtml(text: String): String {
    return text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}

private val MATH_PATTERN = Regex("""\$\$([\s\S]+?)\$\$|\$((?:\\\$|[^$])+?)\$""")
private val CURRENCY_SPAN = Regex("""^\d[\d,]*(?:\.\d+)?(?:\s+[A-Za-z][\w,]*)+$""")

@SuppressLint("ViewConstructor")
private class MathWebView(context: Context) : WebView(context) {
    var measureGeneration: Int = 0
    var heightState: MutableIntState? = null
    var cacheKey: String = ""

    override fun onTouchEvent(event: MotionEvent): Boolean = false
    override fun onInterceptTouchEvent(event: MotionEvent): Boolean = false

    fun loadHtml(html: String) {
        loadDataWithBaseURL(
            "file:///android_asset/katex/",
            html,
            "text/html",
            "utf-8",
            null,
        )
    }
}

private fun wrapHtml(body: String, textSizeSp: Int, textColor: String, fontWeight: Int): String {
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0"/>
          <link rel="stylesheet" href="katex.min.css"/>
          <script src="katex.min.js"></script>
          <style>
            html, body { margin: 0; padding: 0; background: transparent; height: auto; overflow: visible; }
            body {
              color: $textColor;
              font-size: ${textSizeSp}px;
              font-weight: $fontWeight;
              line-height: 1.5;
              font-family: sans-serif;
            }
            p { margin: 0 0 0.7em 0; }
            p:last-child { margin-bottom: 0; }
            .display { margin: 0.4em 0 0.8em 0; overflow-x: auto; }
            .katex { font-size: 1.08em; }
          </style>
        </head>
        <body>
          $body
          <script>
            function decodeTex(tex) {
              var box = document.createElement('textarea');
              box.innerHTML = tex;
              return box.value;
            }
            function renderAll() {
              var nodes = document.body.querySelectorAll('p, .display');
              nodes.forEach(function(node) {
                var html = node.innerHTML;
                html = html.replace(/\\\[([\s\S]+?)\\\]/g, function(_, tex) {
                  return katex.renderToString(decodeTex(tex), {displayMode: true, throwOnError: false});
                });
                html = html.replace(/\\\(([\s\S]+?)\\\)/g, function(_, tex) {
                  return katex.renderToString(decodeTex(tex), {displayMode: false, throwOnError: false});
                });
                node.innerHTML = html;
              });
            }
            function reportHeight() {
              var nodes = document.body.querySelectorAll('p, .display');
              if (!nodes.length) return 0;
              var top = 1e9;
              var bottom = 0;
              nodes.forEach(function(node) {
                var rect = node.getBoundingClientRect();
                if (rect.height <= 0) return;
                top = Math.min(top, rect.top);
                bottom = Math.max(bottom, rect.bottom);
              });
              if (bottom <= top) return 0;
              var height = Math.ceil(bottom - Math.min(top, 0));
              if (window.SummitMath && height > 0) SummitMath.report(height);
              return height;
            }
            renderAll();
            reportHeight();
            if (window.ResizeObserver) {
              new ResizeObserver(function() { reportHeight(); }).observe(document.body);
            }
            setTimeout(reportHeight, 80);
            setTimeout(reportHeight, 240);
          </script>
        </body>
        </html>
    """.trimIndent()
}
