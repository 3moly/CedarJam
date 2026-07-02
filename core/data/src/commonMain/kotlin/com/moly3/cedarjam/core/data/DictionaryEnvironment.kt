package com.moly3.cedarjam.core.data

import com.moly3.cedarjam.core.domain.model.DictionaryEntry
import com.moly3.cedarjam.core.domain.repository.IDictionaryEnvironment
import com.moly3.cedarjam.core.net.DictionaryClient

class DictionaryEnvironment : IDictionaryEnvironment {

    private val client by lazy { DictionaryClient() }

    override suspend fun lookup(word: String, lang: String): DictionaryEntry? =
        client.lookup(word, lang)
}
