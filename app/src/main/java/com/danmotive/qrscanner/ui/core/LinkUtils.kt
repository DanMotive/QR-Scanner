package com.danmotive.qrscanner.ui.core

import java.net.URI
import java.net.URISyntaxException

fun isWebUrl(text: String): Boolean {
    val uri = try {
        URI(text)
    } catch (_: URISyntaxException) {
        return false
    }
    return (uri.scheme.equals("http", ignoreCase = true) ||
        uri.scheme.equals("https", ignoreCase = true)) &&
        !uri.host.isNullOrBlank() &&
        (uri.port == -1 || uri.port in 1..65535)
}
