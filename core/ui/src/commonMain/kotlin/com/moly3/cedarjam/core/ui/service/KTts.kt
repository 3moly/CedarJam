package com.moly3.cedarjam.core.ui.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

object TtsState {
    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.Main)
    private var job: kotlinx.coroutines.Job? = null

    fun speak(text: String, langCode: String) {
        if (text.isBlank()) return
        KTts.speak(text, langCode)
        
        job?.cancel()
        job = scope.launch {
            _isSpeaking.value = true
            val duration = 800L + text.length * 80L
            delay(duration)
            _isSpeaking.value = false
        }
    }
}

/**
 * Platform text-to-speech (L3): speaks [text] in [langCode] (a BCP-47 / ISO code like "en", "ja").
 * Best-effort and fire-and-forget — silently does nothing if speech is unavailable.
 */
expect object KTts {
    fun speak(text: String, langCode: String)
}
