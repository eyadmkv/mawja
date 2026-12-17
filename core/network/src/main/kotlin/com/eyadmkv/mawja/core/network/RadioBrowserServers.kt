package com.eyadmkv.mawja.core.network

import java.net.InetAddress

/**
 * Server rotation for Radio Browser (docs/DATA_SOURCES.md: resolve `all.api.radio-browser.info`,
 * shuffle, fail over).
 *
 * The resolver returns base URLs; [current] is the one to talk to and [rotate] moves to the next
 * when a call fails. Kept separate from the HTTP client so the order can be tested without a
 * network.
 */
class RadioBrowserServers(
    private val resolve: () -> List<String> = ::resolveDirectory,
) {

    private var servers: List<String> = emptyList()
    private var index = 0

    @Synchronized
    fun current(): String {
        ensureLoaded()
        return servers[index % servers.size]
    }

    @Synchronized
    fun rotate(): String {
        ensureLoaded()
        index = (index + 1) % servers.size
        return servers[index]
    }

    @Synchronized
    fun knownServers(): List<String> {
        ensureLoaded()
        return servers
    }

    private fun ensureLoaded() {
        if (servers.isEmpty()) {
            servers = resolve().distinct().ifEmpty { listOf(FALLBACK_SERVER) }.shuffled()
        }
    }

    companion object {
        const val FALLBACK_SERVER = "https://de1.api.radio-browser.info"

        /**
         * `all.api.radio-browser.info` is a round-robin name; its records reverse-resolve to the
         * individual mirrors (de1, de2, nl1...), which is what we want to talk to, because the
         * bare IP would not match the mirrors' certificates.
         */
        fun resolveDirectory(): List<String> = runCatching {
            InetAddress.getAllByName(ALL_SERVERS_HOST)
                .mapNotNull { runCatching { it.canonicalHostName }.getOrNull() }
                .filter { it.contains("radio-browser.info") && it != ALL_SERVERS_HOST }
                .distinct()
                .map { "https://$it" }
        }.getOrDefault(emptyList())

        private const val ALL_SERVERS_HOST = "all.api.radio-browser.info"
    }
}
