package com.moly3.cedarjam.core.ui.service

import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance

/** iOS TTS via AVFoundation's speech synthesizer. */
actual object KTts {

    private val synthesizer = AVSpeechSynthesizer()

    actual fun speak(text: String, langCode: String) {
        if (text.isBlank()) return
        val utterance = AVSpeechUtterance(string = text)
        AVSpeechSynthesisVoice.voiceWithLanguage(langCode.ifBlank { "en" })?.let { utterance.voice = it }
        synthesizer.speakUtterance(utterance)
    }
}
