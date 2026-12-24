package com.pradhul.forge.wallpaper

/**
 * Suffix-safe allowlist for Pinterest's own hosts. Rejects lookalikes such as
 * `pinterest.com.evil.com`, `notpinterest.com`, and `pinterest.evil.com`.
 */
object PinterestHosts {
    private val CC_TLD = Regex(
        "^([a-z0-9-]+\\.)*pinterest\\.(co\\.[a-z]{2}|com\\.[a-z]{2}|[a-z]{2})$"
    )

    fun allowed(host: String?): Boolean {
        val h = normalize(host) ?: return false
        if (suffixMatch(h, "pin.it")) return true
        if (suffixMatch(h, "pinimg.com")) return true
        if (suffixMatch(h, "pinterest.com")) return true
        return CC_TLD.matches(h)
    }

    fun normalize(host: String?): String? {
        if (host.isNullOrBlank()) return null
        val trimmed = host.trim().trimEnd('.').lowercase()
        if (trimmed.isEmpty() || trimmed.startsWith('.')) return null
        return trimmed
    }

    fun suffixMatch(host: String, root: String): Boolean {
        val h = host.lowercase().trimEnd('.')
        val r = root.lowercase().trimEnd('.')
        return h == r || h.endsWith(".$r")
    }
}
