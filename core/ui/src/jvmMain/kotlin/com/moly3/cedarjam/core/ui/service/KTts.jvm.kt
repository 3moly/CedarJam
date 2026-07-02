package com.moly3.cedarjam.core.ui.service

/** Desktop TTS via the macOS `say` command; a no-op (caught) on other desktop OSes. */
import java.util.concurrent.ConcurrentHashMap

actual object KTts {
    private val activeProcesses = ConcurrentHashMap.newKeySet<Process>()

    actual fun speak(text: String, langCode: String) {
        if (text.isBlank()) return
        val os = System.getProperty("os.name", "").lowercase()
        val cleanLang = langCode.trim().lowercase().take(2)
        
        kotlin.concurrent.thread(isDaemon = true) {
            var process: Process? = null
            try {
                when {
                    os.contains("win") -> {
                        // Windows: PowerShell Speech Synthesis with dynamic language selection
                        val escapedText = text.replace("'", "''")
                        val psScript = """
                            ${'$'}synth = New-Object System.Speech.Synthesis.SpeechSynthesizer;
                            ${'$'}voice = (${'$'}synth.GetInstalledVoices() | Where-Object { 
                                ${'$'}_.VoiceInfo.Culture.TwoLetterISOLanguageName -eq '$cleanLang' 
                            })[0];
                            if (${'$'}voice) {
                                ${'$'}synth.SelectVoice(${'$'}voice.VoiceInfo.Name)
                            };
                            ${'$'}synth.Speak('$escapedText')
                        """.trimIndent().replace("\n", " ")
                        
                        process = ProcessBuilder("powershell", "-Command", psScript)
                            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                            .redirectError(ProcessBuilder.Redirect.DISCARD)
                            .start()
                        activeProcesses.add(process)
                        process.waitFor()
                    }
                    os.contains("mac") -> {
                        // macOS: say command mapping common languages to default macOS voices
                        val voice = when (cleanLang) {
                            "ja" -> "Kyoko"
                            "es" -> "Monica"
                            "ru" -> "Milena"
                            "zh" -> "Tingting"
                            "ko" -> "Yuna"
                            "fr" -> "Thomas"
                            "de" -> "Anna"
                            "it" -> "Alice"
                            else -> null
                        }
                        process = if (voice != null) {
                            ProcessBuilder("say", "-v", voice, text)
                        } else {
                            ProcessBuilder("say", text)
                        }.redirectOutput(ProcessBuilder.Redirect.DISCARD)
                         .redirectError(ProcessBuilder.Redirect.DISCARD)
                         .start()
                        activeProcesses.add(process)
                        process.waitFor()
                    }
                    else -> {
                        // Linux and others: espeak command (best-effort)
                        process = ProcessBuilder("espeak", text)
                            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                            .redirectError(ProcessBuilder.Redirect.DISCARD)
                            .start()
                        activeProcesses.add(process)
                        process.waitFor()
                    }
                }
            } catch (_: Exception) {
                // Best-effort; ignore exceptions.
            } finally {
                process?.let { activeProcesses.remove(it) }
            }
        }
    }
}
