package com.phoneuse.app

import java.io.IOException
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI

/**
 * The proxy the app's HTTP clients use. The phone's system proxy is used by default (that is how many people
 * reach a model through a local relay, e.g. 127.0.0.1:8888); Settings can turn it off for a direct connection.
 */
object AppProxy : ProxySelector() {
    @Volatile
    var useSystem: Boolean = true

    override fun select(uri: URI?): List<Proxy> {
        if (!useSystem) return listOf(Proxy.NO_PROXY)
        return try {
            ProxySelector.getDefault()?.select(uri) ?: listOf(Proxy.NO_PROXY)
        } catch (_: Exception) {
            listOf(Proxy.NO_PROXY)
        }
    }

    override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) = Unit
}
