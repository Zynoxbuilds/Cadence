package com.example

import com.example.data.AmbientPreset
import com.example.domain.AmbientMixEngine
import com.example.domain.AmbientMixRecipe
import com.example.domain.AmbientMixState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientMixTest {

    @Test
    fun serializeAndDeserializeRoundTripPreservesLayers() {
        val original = AmbientMixEngine.applyRecipe(AmbientMixRecipe.MIDNIGHT_CODING, preserveCustomVolume = 50)
        val csv = AmbientMixEngine.serializeMix(original)
        val restored = AmbientMixEngine.deserializeMix(csv)

        assertEquals(original.activeLayers, restored.activeLayers)
        assertEquals(AmbientMixRecipe.MIDNIGHT_CODING, restored.activeRecipe)
        assertTrue(restored.customActive)
        assertEquals(50, restored.volumeFor(AmbientPreset.CUSTOM))
    }

    @Test
    fun deserializeFallsBackToLegacySinglePresetWhenMissing() {
        val legacyRain = AmbientMixEngine.deserializeMix(null, fallbackPreset = AmbientPreset.RAIN)
        assertEquals(1, legacyRain.activeCount)
        assertEquals(70, legacyRain.volumeFor(AmbientPreset.RAIN))
        assertEquals("Soft Rain", legacyRain.summaryLabel)

        val explicitEmpty = AmbientMixEngine.deserializeMix("", fallbackPreset = AmbientPreset.RAIN)
        assertTrue(explicitEmpty.isSilent)
        assertEquals("Silent", explicitEmpty.summaryLabel)
        assertEquals("Sound", explicitEmpty.shortPillLabel)
    }

    @Test
    fun toggleAndVolumeUpdatesRespectBoundsAndRecipeMatching() {
        var state = AmbientMixEngine.applyRecipe(AmbientMixRecipe.RAINY_LIBRARY)
        assertEquals("Rainy Library", state.summaryLabel)
        assertEquals("Rainy", state.shortPillLabel)

        state = AmbientMixEngine.setLayerVolume(state, AmbientPreset.BROWN_NOISE, 120)
        assertEquals(100, state.volumeFor(AmbientPreset.BROWN_NOISE))
        assertNull(state.activeRecipe)
        assertEquals("2 layers blended", state.summaryLabel)
        assertEquals("2 layers", state.shortPillLabel)

        state = AmbientMixEngine.toggleLayer(state, AmbientPreset.RAIN)
        assertEquals(0, state.volumeFor(AmbientPreset.RAIN))
        assertEquals(1, state.activeCount)

        state = AmbientMixEngine.toggleLayer(state, AmbientPreset.SOFT_PAD)
        assertEquals(AmbientMixEngine.DEFAULT_TOGGLE_VOLUME, state.volumeFor(AmbientPreset.SOFT_PAD))
        assertFalse(state.isSilent)
    }

    @Test
    fun headroomScalePreventsGainSpikeWithMultipleLayers() {
        assertEquals(0f, AmbientMixEngine.headroomScale(emptyList()), 0.001f)
        assertEquals(1f, AmbientMixEngine.headroomScale(listOf(0.6f)), 0.001f)

        val twoEqual = AmbientMixEngine.headroomScale(listOf(0.6f, 0.6f))
        assertTrue(twoEqual < 0.75f && twoEqual > 0.65f)

        val fourEqual = AmbientMixEngine.headroomScale(listOf(0.5f, 0.5f, 0.5f, 0.5f))
        assertTrue(fourEqual <= 0.55f && fourEqual >= 0.35f)
    }

    @Test
    fun primaryPresetMatchesLoudestActiveLayer() {
        val state = AmbientMixState(
            mapOf(
                AmbientPreset.RAIN to 35,
                AmbientPreset.DEEP_SPACE to 80,
                AmbientPreset.PINK_NOISE to 20
            )
        )
        assertEquals(AmbientPreset.DEEP_SPACE, state.primaryPreset)
    }
}
