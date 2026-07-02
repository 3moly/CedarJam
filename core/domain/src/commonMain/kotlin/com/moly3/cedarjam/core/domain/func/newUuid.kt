package com.moly3.cedarjam.core.domain.func

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * A fresh random UUID string, used as the stable cross-device identity for sync-mergeable DB rows.
 * Stable across devices (unlike the local AUTOINCREMENT id), so the merge engine can match rows.
 */
@OptIn(ExperimentalUuidApi::class)
fun newUuid(): String = Uuid.random().toString()
