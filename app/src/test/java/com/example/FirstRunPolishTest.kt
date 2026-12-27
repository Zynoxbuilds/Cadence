package com.example

import com.example.core.LaunchReadinessPolicy
import com.example.ui.components.BotanicalEmptyMotif
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirstRunPolishTest {

    @Test
    fun splashReleasesImmediatelyWhenReady() {
        assertFalse(LaunchReadinessPolicy.shouldKeepSplash(authOrProfileReady = true, elapsedMs = 0L))
        assertFalse(LaunchReadinessPolicy.shouldKeepSplash(authOrProfileReady = true, elapsedMs = 450L))
    }

    @Test
    fun splashHoldsUntilTimeoutWhenPending() {
        assertTrue(LaunchReadinessPolicy.shouldKeepSplash(authOrProfileReady = false, elapsedMs = 0L))
        assertTrue(LaunchReadinessPolicy.shouldKeepSplash(authOrProfileReady = false, elapsedMs = 1_199L))
        assertFalse(LaunchReadinessPolicy.shouldKeepSplash(authOrProfileReady = false, elapsedMs = 1_200L))
        assertFalse(LaunchReadinessPolicy.shouldKeepSplash(authOrProfileReady = false, elapsedMs = 2_400L))
    }

    @Test
    fun allBotanicalMotifsExposeAccessibleDescriptions() {
        val motifs = BotanicalEmptyMotif.entries
        assertEquals(7, motifs.size)
        motifs.forEach { motif ->
            assertTrue("Expected non-blank label for $motif", motif.semanticLabel.isNotBlank())
        }
    }
}
