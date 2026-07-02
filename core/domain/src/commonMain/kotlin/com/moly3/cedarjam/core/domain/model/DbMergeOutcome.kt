package com.moly3.cedarjam.core.domain.model

/**
 * Result of merging the server's workspace DB into the local one ([IWorkspaceEnvironment.mergeServerDatabase]).
 * After a merge the local DB is the superset and is force-uploaded with [modifiedTime]/[contentHash]
 * so other devices converge on it.
 */
data class DbMergeOutcome(
    val modifiedTime: Long,
    val contentHash: String,
    val changedRows: Int,
)
