package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.model.DictionaryEntry
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Parses a [Free Dictionary API](https://dictionaryapi.dev) response (L8) into a [DictionaryEntry].
 * Pure and unit-testable, decoupled from the HTTP layer; returns null for an empty/error body.
 */
object DictionaryParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(body: String): DictionaryEntry? {
        val entries = try {
            json.decodeFromString<List<ApiEntry>>(body)
        } catch (_: Exception) {
            return null
        }
        val first = entries.firstOrNull() ?: return null
        val phonetic = first.phonetic?.takeIf { it.isNotBlank() }
            ?: first.phonetics.firstOrNull { !it.text.isNullOrBlank() }?.text
        val meaning = first.meanings.firstOrNull()
        return DictionaryEntry(
            word = first.word ?: return null,
            phonetic = phonetic,
            definition = meaning?.definitions?.firstOrNull { !it.definition.isNullOrBlank() }?.definition,
            partOfSpeech = meaning?.partOfSpeech,
        )
    }

    @Serializable
    private data class ApiEntry(
        val word: String? = null,
        val phonetic: String? = null,
        val phonetics: List<ApiPhonetic> = emptyList(),
        val meanings: List<ApiMeaning> = emptyList(),
    )

    @Serializable
    private data class ApiPhonetic(val text: String? = null)

    @Serializable
    private data class ApiMeaning(
        @SerialName("partOfSpeech") val partOfSpeech: String? = null,
        val definitions: List<ApiDefinition> = emptyList(),
    )

    @Serializable
    private data class ApiDefinition(val definition: String? = null)
}
