package com.eyadmkv.mawja.core.model

/**
 * The update decision, kept away from the network and the installer so it can be reasoned about and
 * tested on its own.
 *
 * The rule is fail open in every direction: an update is only ever offered when a newer version is
 * known to exist, it is never offered twice in a day, and nothing here can block the app.
 */
object Update {

    /** "v0.4.0", "0.4.0" and "0.4" all mean the same thing: 0, 4, 0. */
    fun parse(version: String?): List<Int>? {
        val trimmed = version?.trim()?.removePrefix("v")?.removePrefix("V") ?: return null
        if (trimmed.isEmpty()) return null
        val parts = trimmed.split('.', '-', '+')
        val numbers = parts.map { it.toIntOrNull() ?: return null }
        return if (numbers.isEmpty()) null else numbers
    }

    /** True when [latest] is a strictly newer version than [installed]. Equal is not newer. */
    fun isNewer(latest: String?, installed: String?): Boolean {
        val a = parse(latest) ?: return false
        val b = parse(installed) ?: return false
        for (index in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(index) { 0 }
            val right = b.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    /**
     * @param today a day stamp such as "2026-12-18"; the same stamp as [lastPromptedOn] means the
     * user has already been asked today and is not asked again.
     */
    fun shouldPrompt(
        installed: String?,
        latest: String?,
        lastPromptedOn: String?,
        today: String,
    ): Boolean {
        if (!isNewer(latest, installed)) return false
        if (lastPromptedOn == today) return false
        return true
    }

    /** The one asset worth offering: a signed APK attached to a real release. */
    fun isInstallableAsset(name: String?): Boolean =
        name?.endsWith(".apk", ignoreCase = true) == true

    /** One file attached to a release, as the API reports it. */
    data class Asset(val name: String, val sizeBytes: Long, val url: String)

    /**
     * The asset to install, out of everything a release carries.
     *
     * The first `.apk` was the old rule, and it was the wrong one: a release can carry anything, and
     * the app should never offer a file that is merely apk-shaped. This one is named the way this
     * app names its own build, `mawja-*.apk`, and when a release has no such file the largest `.apk`
     * is the fallback rather than whichever happened to be listed first.
     */
    fun apkToInstall(assets: List<Asset>): Asset? {
        val apks = assets.filter { isInstallableAsset(it.name) }
        if (apks.isEmpty()) return null
        val named = apks.filter { it.name.startsWith(APP_ASSET_PREFIX, ignoreCase = true) }
        return (named.ifEmpty { apks }).maxByOrNull { it.sizeBytes }
    }

    /** The prefix every build of this app is published under. */
    private const val APP_ASSET_PREFIX = "mawja"
}
