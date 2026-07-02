package com.moly3.cedarjam.pages.page_training.ui.internal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.moly3.cedarjam.core.ui.service.IJvmBrowserService
import com.moly3.cedarjam.features.feature_browser.BrowserPreInitUI
import com.moly3.cedarjam.features.feature_file_view.MidiScreenGen
import com.moly3.cedarjam.features.feature_file_view.evaluate
import com.multiplatform.webview.web.LoadingState
import com.multiplatform.webview.web.WebView
import com.multiplatform.webview.web.rememberWebViewStateWithHTMLData

/**
 * Renders a chord on a grand staff using the existing VexFlow page ([MidiScreenGen]).
 * The page is loaded once; new prompts are pushed via its `refreshNotes(key, chord)` JS
 * bridge once the page has finished loading (so the function is defined).
 */
@Composable
fun NotationView(
    jvmBrowserService: IJvmBrowserService,
    notes: List<Int>,
    keySignature: String?,
    modifier: Modifier = Modifier,
) {
    BrowserPreInitUI(jvmBrowserService = jvmBrowserService) {
        val initialHtml = remember { MidiScreenGen.genHtml(keySignature, notes.ifEmpty { listOf(60) }) }
        val state = rememberWebViewStateWithHTMLData(data = initialHtml)
        val loading = state.loadingState

        LaunchedEffect(loading, notes, keySignature) {
            if (loading is LoadingState.Finished) {
                val keyArg = keySignature?.let { "'$it'" } ?: "null"
                val chordArg = notes.joinToString(prefix = "[", postfix = "]")
                evaluate(state.nativeWebView, "refreshNotes($keyArg, $chordArg)")
            }
        }

        WebView(modifier = modifier, state = state)
    }
}
