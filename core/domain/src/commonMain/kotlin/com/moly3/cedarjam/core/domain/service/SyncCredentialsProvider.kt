package com.moly3.cedarjam.core.domain.service

/**
 * Supplies the live sync identity (username), read at call time so a username change made in settings
 * takes effect without restarting. The server URL and auth token are fixed at build time
 * (see [com.moly3.cedarjam.core.domain.SyncServerConfig]) and are not part of this.
 */
interface SyncCredentialsProvider {
    /** Username used to scope data on the server. Never blank (falls back to a default). */
    fun username(): String
}
