package com.moly3.cedarjam.core.domain.usecase

import com.moly3.cedarjam.core.domain.model.ResultWrapper
import com.moly3.cedarjam.core.domain.model.UIState
import com.moly3.cedarjam.core.domain.repository.IWorkspaceEnvironment
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow

interface ISyncUseCase {
    suspend fun clearSending()
    fun sendingBranchFlow(): Flow<UIState<SyncStatusChannel, String>>
    suspend fun syncronize(
        workspace: IWorkspaceEnvironment,
        isAbsoluteNewLocal: Boolean
    ): ResultWrapper<SyncStatus2, String>

    suspend fun getStatus(workspace: IWorkspaceEnvironment): ResultWrapper<GetSyncStatus, String>
}

/** A single file pending sync, with its byte size when known (for the ↑/↓ lists in the UI). */
data class SyncFileItem(
    val relativePath: String,
    val size: Long?,
)

data class GetSyncStatus(
    val toUpload: ImmutableList<SyncFileItem>,
    val toDownload: ImmutableList<SyncFileItem>,
) {
    val uploadBytes: Long get() = toUpload.sumOf { it.size ?: 0L }
    val downloadBytes: Long get() = toDownload.sumOf { it.size ?: 0L }
}

data class SyncStatus2(
    val isLoading: Boolean
)