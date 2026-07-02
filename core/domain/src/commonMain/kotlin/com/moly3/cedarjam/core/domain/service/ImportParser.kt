package com.moly3.cedarjam.core.domain.service

/** One row parsed from pasted/CSV text (E3.2). */
data class ParsedImportRow(
    val name: String,
    val translation: String? = null,
    val pronunciation: String? = null,
    val exampleSentence: String? = null,
)

/**
 * Parses pasted text into collection rows. One row per non-blank line; columns are
 * split by TAB (spreadsheet paste), else `;`, else `,`. Column order is
 * name, translation, pronunciation, example. Lines with a blank name are dropped.
 */
object ImportParser {
    fun parse(text: String): List<ParsedImportRow> =
        text.lineSequence()
            .map { it.trimEnd('\r') }
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val cols = splitColumns(line)
                val name = cols.getOrNull(0)?.trim().orEmpty()
                if (name.isEmpty()) {
                    null
                } else {
                    ParsedImportRow(
                        name = name,
                        translation = cols.col(1),
                        pronunciation = cols.col(2),
                        exampleSentence = cols.col(3),
                    )
                }
            }
            .toList()

    private fun List<String>.col(index: Int): String? =
        getOrNull(index)?.trim()?.takeIf { it.isNotEmpty() }

    private fun splitColumns(line: String): List<String> = when {
        line.contains('\t') -> line.split('\t')
        line.contains(';') -> line.split(';')
        line.contains(',') -> line.split(',')
        else -> listOf(line)
    }
}
