package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.example.viewmodel.StudioTool
import com.example.viewmodel.TransformMode
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ThreeStudioWebView(
  documentJson: String,
  docRevision: Int,
  is2DMode: Boolean,
  activeTool: StudioTool,
  transformMode: TransformMode,
  wallSnapEnabled: Boolean,
  showCeiling: Boolean,
  resetCameraTrigger: Int,
  onEngineEvent: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val latestEventCallback by rememberUpdatedState(onEngineEvent)
  var engineReady by remember { mutableStateOf(false) }

  val assetLoader = remember(context) {
    WebViewAssetLoader.Builder()
      .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
      .build()
  }

  val mainHandler = remember { Handler(Looper.getMainLooper()) }

  val webView = remember(context) {
    WebView(context).apply {
      layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
      )
      setBackgroundColor(Color.parseColor("#FAF8F5"))
      settings.javaScriptEnabled = true
      settings.domStorageEnabled = true
      settings.allowFileAccess = false
      settings.allowContentAccess = false
      settings.cacheMode = WebSettings.LOAD_DEFAULT
      settings.useWideViewPort = true
      settings.loadWithOverviewMode = true

      webViewClient = object : WebViewClient() {
        override fun shouldInterceptRequest(
          view: WebView,
          request: WebResourceRequest,
        ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)
      }

      addJavascriptInterface(
        object {
          @JavascriptInterface
          fun onEvent(json: String) {
            mainHandler.post {
              val type = runCatching { JSONObject(json).optString("type") }.getOrNull()
              if (type == "engineReady") {
                engineReady = true
              } else {
                latestEventCallback(json)
              }
            }
          }
        },
        "AndroidBridge",
      )

      loadUrl("https://appassets.androidplatform.net/assets/studio/index.html")
    }
  }

  DisposableEffect(webView) {
    onDispose {
      webView.removeJavascriptInterface("AndroidBridge")
      webView.stopLoading()
      webView.destroy()
    }
  }

  LaunchedEffect(engineReady, docRevision) {
    if (engineReady) {
      webView.evaluateJavascript("window.StudioEngine.loadDocument($documentJson);", null)
    }
  }

  LaunchedEffect(engineReady, is2DMode) {
    if (engineReady) {
      val mode = if (is2DMode) "2d" else "3d"
      webView.evaluateJavascript("window.StudioEngine.setCameraMode('$mode');", null)
    }
  }

  LaunchedEffect(engineReady, activeTool) {
    if (engineReady) {
      val toolStr = when (activeTool) {
        StudioTool.SELECT -> "select"
        StudioTool.DRAW_WALL -> "draw_wall"
        StudioTool.ADD_DOOR -> "add_door"
        StudioTool.ADD_WINDOW -> "add_window"
        StudioTool.MEASURE -> "measure"
      }
      webView.evaluateJavascript("window.StudioEngine.setTool('$toolStr');", null)
    }
  }

  LaunchedEffect(engineReady, transformMode) {
    if (engineReady) {
      webView.evaluateJavascript(
        "window.StudioEngine.setTransformMode('${transformMode.wireValue}');",
        null,
      )
    }
  }

  LaunchedEffect(engineReady, wallSnapEnabled) {
    if (engineReady) {
      webView.evaluateJavascript("window.StudioEngine.setWallSnap($wallSnapEnabled);", null)
    }
  }

  LaunchedEffect(engineReady, showCeiling) {
    if (engineReady) {
      webView.evaluateJavascript("window.StudioEngine.setShowCeiling($showCeiling);", null)
    }
  }

  LaunchedEffect(engineReady, resetCameraTrigger) {
    if (engineReady && resetCameraTrigger > 0) {
      webView.evaluateJavascript("window.StudioEngine.resetCamera();", null)
    }
  }

  AndroidView(
    factory = { webView },
    modifier = modifier,
  )
}
