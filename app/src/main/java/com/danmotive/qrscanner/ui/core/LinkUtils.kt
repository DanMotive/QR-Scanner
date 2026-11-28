package com.danmotive.qrscanner.ui.core

import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

private val blockedSchemes = setOf(
    "javascript", "data", "file", "content", "intent", "android-app",
    "android.resource", "resource", "about", "blob", "jar", "vbscript"
)

private val nonHierarchicalAppSchemes = setOf(
    "mailto", "tel", "sms", "smsto", "mms", "mmsto", "geo", "google.navigation"
)

private fun parseLink(text: String): URI? = try {
    URI(text.trim())
} catch (_: URISyntaxException) {
    null
}

private fun URI.isWebLink(): Boolean =
    (scheme.equals("http", ignoreCase = true) || scheme.equals("https", ignoreCase = true)) &&
        !host.isNullOrBlank() && (port == -1 || port in 1..65535)

fun isWebUrl(text: String): Boolean = parseLink(text)?.isWebLink() == true

fun isOpenableLink(text: String): Boolean {
    val uri = parseLink(text) ?: return false
    val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
    if (scheme in blockedSchemes) return false
    if (scheme == "http" || scheme == "https") return uri.isWebLink()
    if (uri.rawSchemeSpecificPart.isNullOrBlank()) return false

    // Accept standard actions without //, but keep QR payloads such as Wi-Fi: as text.
    if (scheme in nonHierarchicalAppSchemes) return true

    // Custom application schemes use scheme://destination; Android finds the handler.
    return !uri.isOpaque && !uri.rawAuthority.isNullOrBlank() &&
        (uri.port == -1 || uri.port in 1..65535)
}
