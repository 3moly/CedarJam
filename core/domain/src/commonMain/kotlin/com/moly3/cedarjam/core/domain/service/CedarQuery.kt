package com.moly3.cedarjam.core.domain.service

import com.moly3.cedarjam.core.domain.model.CollectionId
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO

/**
 * A tiny "dataview"-style query over collection rows (B2). Space-separated predicates, AND-ed:
 *  - `collection:Name` — rows in a collection (by name, case-insensitive)
 *  - `completed:true` / `completed:false`
 *  - `due` — rows due for review now
 *
 * Pure and unit-testable; [ObsGraphEco.fileQueriesFlow] runs it against the live rows.
 */
data class CedarQuery(
    val collectionName: String? = null,
    val completed: Boolean? = null,
    val due: Boolean = false,
) {
    fun matches(row: CollectionRowDTO, collectionNamesById: Map<CollectionId, String>, now: Long): Boolean {
        collectionName?.let { wanted ->
            val name = collectionNamesById[row.collectionId] ?: return false
            if (!name.equals(wanted, ignoreCase = true)) return false
        }
        if (completed != null && row.isCompleted != completed) return false
        if (due) {
            val next = row.nextReviewTime ?: return false
            if (next > now) return false
        }
        return true
    }

    companion object {
        fun parse(text: String): CedarQuery {
            var collection: String? = null
            var completed: Boolean? = null
            var due = false
            for (token in text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }) {
                when {
                    token.startsWith("collection:", ignoreCase = true) ->
                        collection = token.substringAfter(':').trim().takeIf { it.isNotEmpty() }
                    token.equals("completed:true", ignoreCase = true) -> completed = true
                    token.equals("completed:false", ignoreCase = true) -> completed = false
                    token.equals("due", ignoreCase = true) -> due = true
                }
            }
            return CedarQuery(collection, completed, due)
        }

        /** Runs [parse] + filter, returning matching rows in their given order. */
        fun execute(
            queryText: String,
            rows: List<CollectionRowDTO>,
            collectionNamesById: Map<CollectionId, String>,
            now: Long,
        ): List<CollectionRowDTO> {
            val query = parse(queryText)
            return rows.filter { query.matches(it, collectionNamesById, now) }
        }
    }
}
