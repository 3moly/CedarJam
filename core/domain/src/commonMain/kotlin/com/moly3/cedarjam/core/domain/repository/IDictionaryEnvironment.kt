package com.moly3.cedarjam.core.domain.repository

import com.moly3.cedarjam.core.domain.model.DictionaryEntry

/** Looks up a word's definition + phonetic for a language (L8). */
interface IDictionaryEnvironment {
    suspend fun lookup(word: String, lang: String): DictionaryEntry?
}
