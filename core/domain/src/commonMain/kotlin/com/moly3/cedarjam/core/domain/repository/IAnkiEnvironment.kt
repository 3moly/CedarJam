package com.moly3.cedarjam.core.domain.repository

import com.moly3.cedarjam.core.domain.model.anki.AnkiNote

interface IAnkiEnvironment {
    suspend fun ping(): Boolean

    /** Push CedarJam rows to Anki (export). Upserts by the `Front` field. */
    suspend fun importNotes(deckName: String, notes: List<AnkiNote>): Boolean

    /**
     * Pull every note in [deckName] back from Anki (import). Returns the notes
     * with their Anki `noteId` set so callers can reconcile. Empty when Anki is
     * unreachable. The reverse of [importNotes] (E2.5 two-way round-trip).
     */
    suspend fun fetchNotes(deckName: String): List<AnkiNote>
}