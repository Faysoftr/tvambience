package com.faysoft.tvambience.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object RemoteCatalogFetcher {

    const val PRIMARY_URL =
        "https://cdn.jsdelivr.net/gh/Faysoftr/tvambience@main/remote/remote_catalog.json"
    const val FALLBACK_URL =
        "https://raw.githubusercontent.com/Faysoftr/tvambience/main/remote/remote_catalog.json"

    private const val CACHE_FILE_NAME = "remote_catalog_cache.json"
    private const val CONNECT_TIMEOUT_MS = 5000
    private const val READ_TIMEOUT_MS = 8000

    fun isOnline(context: Context): Boolean = runCatching {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE)
            as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(false)

    fun loadCachedPayload(context: Context): RemoteCatalogPayload? = runCatching {
        val file = File(context.applicationContext.filesDir, CACHE_FILE_NAME)
        if (!file.exists()) return null
        RemoteCatalogParser.parse(file.readText(Charsets.UTF_8))
    }.getOrNull()

    fun fetchLatest(context: Context): RemoteCatalogPayload? {
        if (!isOnline(context)) return null
        val jsonBody = downloadJson(PRIMARY_URL) ?: downloadJson(FALLBACK_URL)
        if (!jsonBody.isNullOrBlank()) {
            val parsed = runCatching { RemoteCatalogParser.parse(jsonBody) }.getOrNull()
            if (parsed != null) {
                runCatching {
                    File(context.applicationContext.filesDir, CACHE_FILE_NAME)
                        .writeText(jsonBody, Charsets.UTF_8)
                }
                return parsed
            }
        }
        return loadCachedPayload(context)
    }

    private fun downloadJson(urlString: String): String? = runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
