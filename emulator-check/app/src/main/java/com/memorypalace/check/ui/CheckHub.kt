package com.memorypalace.check.ui

import android.Manifest
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.memorypalace.check.ROOM_STAGE_ID
import com.memorypalace.check.checks.CheckLog
import com.memorypalace.check.checks.checkMicrophone
import com.memorypalace.check.checks.checkNetwork
import com.memorypalace.check.checks.checkPdf
import com.memorypalace.check.checks.checkSpeech
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.containers.StageStyle
import kotlinx.coroutines.launch

@Composable
fun CheckHub() {
    val context = LocalContext.current
    val navigator = LocalSpatialNavigator.current
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf<Bitmap?>(null) }

    val askForMicrophone = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            // One at a time: both checks need the microphone.
            scope.launch {
                checkMicrophone()
                checkSpeech(context)
            }
        } else {
            CheckLog.fail("mic", "permission denied")
        }
    }

    LaunchedEffect(Unit) {
        launch { checkNetwork() }
        launch { page = checkPdf(context) }
    }

    Row(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Memory Palace emulator check")
            Button(onClick = { askForMicrophone.launch(Manifest.permission.RECORD_AUDIO) }) {
                Text("Test mic and speech")
            }
            Button(onClick = {
                scope.launch {
                    val result = navigator.openStage(ROOM_STAGE_ID, StageStyle.Mixed)
                    CheckLog.waiting("open-stage", result.toString())
                }
            }) {
                Text("Open room stage")
            }
            CheckLog.results.toSortedMap().forEach { (name, result) ->
                Text("${result.outcome}  $name: ${result.detail}")
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GestureScene(place = "window", modifier = Modifier.weight(1f).fillMaxWidth())
            WebPage(Modifier.weight(1f).fillMaxWidth())
            page?.let {
                Image(it.asImageBitmap(), "Rendered PDF page", Modifier.weight(1f))
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebPage(modifier: Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                webViewClient = object : WebViewClient() {
                    private var failed = false

                    override fun onReceivedError(
                        view: WebView, request: WebResourceRequest, error: WebResourceError
                    ) {
                        if (request.isForMainFrame) {
                            failed = true
                            CheckLog.fail("webview", "${error.errorCode} ${error.description}")
                        }
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        if (failed) return
                        view.evaluateJavascript("document.title") { title ->
                            CheckLog.pass("webview", "loaded, JavaScript read title $title")
                        }
                    }
                }
                loadUrl("https://example.com")
            }
        },
    )
}
