package com.moly3.cedarjam.core.domain.model

import androidx.compose.runtime.Stable
import kotlinx.serialization.Serializable

/** A looked-up dictionary entry (L8) — enough to seed a vocabulary card. */
@Serializable
@Stable
data class DictionaryEntry(
    val word: String,
    val phonetic: String? = null,
    val definition: String? = null,
    val partOfSpeech: String? = null,
)
