package com.bk.mmovies.data.source.remote

import com.bk.mmovies.core.BuildConfig

val PROXY_BASE_URL: String = BuildConfig.PROXY_BASE_URL.trim().trimEnd('/')
val IS_PROXY_ENABLED: Boolean = PROXY_BASE_URL.isNotBlank()
const val PROXY_PLACEHOLDER_API_KEY = "served-by-proxy"

fun proxiedBaseUrl(
        directBaseUrl: String,
        proxyRoute: String,
        upstreamPath: String
                  ): String {
    return if (IS_PROXY_ENABLED) "$PROXY_BASE_URL/$proxyRoute/$upstreamPath" else directBaseUrl
}

fun apiKeyOrProxyPlaceholder(buildTimeApiKey: String): String {
    return if (IS_PROXY_ENABLED) PROXY_PLACEHOLDER_API_KEY else buildTimeApiKey
}
