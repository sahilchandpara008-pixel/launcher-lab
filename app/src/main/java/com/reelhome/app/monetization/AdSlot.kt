package com.reelhome.app.monetization

/** Main-thread state for a single, consumable fullscreen ad. */
internal class AdSlot<T : Any>(private val clock: () -> Long) {
    private var generation = 0L
    private var loading = false
    private var startedAt = 0L
    private var nextLoad = 0L
    private var expires = 0L
    private var ad: T? = null
    private var failures = 0

    fun begin(): Long? {
        val now = clock()
        // A missing SDK callback must not leave the slot stuck for the entire session.
        if (loading && now - startedAt >= 120_000L) {
            loading = false
            generation++
        }
        if (loading || now < nextLoad || (ad != null && now < expires)) return null
        ad = null
        startedAt = now
        loading = true
        return ++generation
    }

    fun loaded(ticket: Long, value: T) {
        if (generation != ticket || !loading) return
        loading = false
        failures = 0
        expires = clock() + 55 * 60_000L
        ad = value
    }

    fun failed(ticket: Long) {
        if (generation != ticket || !loading) return
        loading = false
        nextLoad = clock() + (60_000L shl failures)
        failures = (failures + 1).coerceAtMost(3)
    }

    fun take(): T? {
        val result = ad
        ad = null
        return result?.takeIf { clock() < expires }
    }

    fun reset() {
        generation++
        nextLoad = 0L
        failures = 0
        ad = null
        loading = false
    }
}

/** Only log recognized categories. The raw SDK message can contain identifiers. */
internal fun consentReason(message: String) = when {
    message.contains("no form", ignoreCase = true) -> "missing-form"
    message.contains("misconfiguration", ignoreCase = true) -> "publisher-configuration"
    message.contains("app ID", ignoreCase = true) -> "app-id"
    message.contains("already", ignoreCase = true) -> "operation-in-progress"
    message.contains("network", ignoreCase = true) -> "network"
    else -> "unknown"
}

internal fun adReason(message: String) = when {
    message.contains("not approved", true) -> "app-not-approved"
    message.contains("no fill", true) -> "no-fill"
    message.contains("javascript", true) -> "javascript"
    message.contains("timeout", true) -> "timeout"
    message.contains("image", true) -> "image"
    message.contains("video", true) -> "video"
    message.contains("internal error", true) -> "internal"
    message.contains("app id", true) -> "app-configuration"
    message.contains("ad unit", true) -> "unit-configuration"
    else -> "unspecified"
}

// One delayed retry for an internal or network error only, never for invalid requests or no-fill.
internal fun retryNative(attempt: Int, code: Int) = attempt == 0 && (code == 0 || code == 2)
