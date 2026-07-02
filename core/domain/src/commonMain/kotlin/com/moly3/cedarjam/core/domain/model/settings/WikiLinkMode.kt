package com.moly3.cedarjam.core.domain.model.settings

import kotlinx.serialization.Serializable

/**
 * How the editor writes `[[ ]]` links to *files* (workspace setting). Tag/row
 * links always use their explicit `tag:` / `row:` prefix regardless of this.
 */
@Serializable
enum class WikiLinkMode {
    /** Shortest form: `[[Note]]` — location-independent, resolved by name. */
    ShortName,

    /** Full relative path with extension: `[[folder/Note.md]]` — explicit. */
    RelativePath,
}
