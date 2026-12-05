package com.esik.app.core.retention

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetentionPolicyTest {
    @Test
    fun expiryIsExactlySevenDaysAfterPublication() {
        val publishedAt = 1_800_000_000_000L
        assertEquals(publishedAt + 604_800_000L, RetentionPolicy.expiresAt(publishedAt))
    }

    @Test
    fun contentExpiresAtTheBoundary() {
        assertTrue(RetentionPolicy.isExpired(100L, 100L))
        assertTrue(RetentionPolicy.isExpired(99L, 100L))
        assertFalse(RetentionPolicy.isExpired(101L, 100L))
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativePublicationTimeIsRejected() {
        RetentionPolicy.expiresAt(-1L)
    }
}