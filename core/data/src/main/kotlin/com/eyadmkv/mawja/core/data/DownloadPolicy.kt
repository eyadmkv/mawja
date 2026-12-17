package com.eyadmkv.mawja.core.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * Whether a download may start right now.
 *
 * One pure function, so the rule is testable without a phone, and one platform check beside it,
 * because "is this a metered connection" is a question only the system can answer.
 */
object DownloadPolicy {

    /**
     * @param overMobileData the user's setting: may downloads use mobile data at all.
     * @param metered whether the connection in use is metered, which is not the same as "not wifi":
     * a phone hotspot the user controls can be unmetered, and a home connection can be metered.
     */
    fun allows(overMobileData: Boolean, metered: Boolean): Boolean = overMobileData || !metered

    /**
     * The system's own answer, read from the active network's capabilities rather than from its
     * transport type, so a hotspot that is not metered is not blocked for no reason.
     */
    fun isMetered(context: Context): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return true
        val network = manager.activeNetwork ?: return true
        val capabilities = manager.getNetworkCapabilities(network) ?: return true
        // No connection at all is not "unmetered"; it is nothing, and a download cannot start.
        if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return true
        return !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }
}
