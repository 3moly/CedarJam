package com.moly3.cedarjam.core.ui.service

import android.content.Context
import android.speech.tts.TextToSpeech
import com.moly3.cedarjam.core.domain.di.AppServiceLocator
import java.util.Locale

/** Android TTS via [TextToSpeech], using the app context from [AppServiceLocator] (as KVibrator does). */
actual object KTts {

    private var engine: TextToSpeech? = null

    actual fun speak(text: String, langCode: String) {
        if (text.isBlank()) return
        val context = AppServiceLocator.appContextProvider.getApplicationContext() as? Context ?: return
        val locale = runCatching { Locale(langCode.ifBlank { "en" }) }.getOrDefault(Locale.ENGLISH)
        val current = engine
        if (current != null) {
            current.language = locale
            current.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cedarjam")
        } else {
            // First call: speak once initialised.
            engine = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    engine?.language = locale
                    engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cedarjam")
                }
            }
        }
    }
}
