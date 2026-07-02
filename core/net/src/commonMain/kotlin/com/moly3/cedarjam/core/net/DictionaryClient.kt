package com.moly3.cedarjam.core.net

import com.moly3.cedarjam.core.domain.model.DictionaryEntry
import com.moly3.cedarjam.core.domain.service.DictionaryParser
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText

/**
 * Looks a word up in the free [Dictionary API](https://dictionaryapi.dev) (L8).
 * Returns null when the word is unknown or the network is unreachable.
 */
class DictionaryClient {

    private val client = HttpClient(getHttpClientEngine())

    suspend fun lookup(word: String, lang: String): DictionaryEntry? {
        val w = word.trim()
        if (w.isEmpty()) return null
        val language = lang.takeIf { it.isNotBlank() } ?: "en"
        return try {
            val body = client
                .get("https://api.dictionaryapi.dev/api/v2/entries/$language/$w")
                .bodyAsText()
            DictionaryParser.parse(body)
        } catch (_: Exception) {
            null
        }
    }
}
