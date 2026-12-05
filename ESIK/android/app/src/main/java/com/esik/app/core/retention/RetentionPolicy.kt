package com.esik.app.core.retention

object RetentionPolicy {
    const val RETENTION_MILLIS: Long = 604_800_000L

    fun expiresAt(publishedAtEpochMillis: Long): Long {
        require(publishedAtEpochMillis >= 0L) { "Publication timestamp must be non-negative" }
        return publishedAtEpochMillis + RETENTION_MILLIS
    }

    fun isExpired(expiresAtEpochMillis: Long, nowEpochMillis: Long): Boolean =
        expiresAtEpochMillis <= nowEpochMillis
}