package com.reelhome.app.network

import com.reelhome.app.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Where TMDB data and images come from. By default the app uses the ReelHome Cloudflare
 * Worker, which works on networks that block TMDB and holds the API key server-side.
 */
object TmdbEndpoints {
    private val proxy: String = BuildConfig.TMDB_PROXY_URL.trim().let { if (it.isEmpty() || it.endsWith("/")) it else "$it/" }

    val usesProxy: Boolean = proxy.isNotEmpty()
    val proxyHost: String? = if (usesProxy) proxy.toHttpUrlOrNull()?.host else null
    val configured: Boolean = usesProxy || BuildConfig.TMDB_API_KEY.isNotBlank()

    val apiBase: String = if (usesProxy) "${proxy}3/" else "https://api.themoviedb.org/3/"
    val imageBase: String = if (usesProxy) "${proxy}t/p/" else "https://image.tmdb.org/t/p/"
}
