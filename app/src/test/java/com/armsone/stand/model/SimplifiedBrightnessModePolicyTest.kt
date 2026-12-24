package com.armsone.stand.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SimplifiedBrightnessModePolicyTest {
    @Test
    fun `half viewport drag spans the full brightness range`() {
        assertEquals(0.5f, SimplifiedBrightnessModePolicy.VERTICAL_DRAG_TRAVEL_RATIO, 0f)
        assertEquals(1f, SimplifiedBrightnessModePolicy.level(0.5f, -250f, 1_000f), 0.0001f)
        assertEquals(0f, SimplifiedBrightnessModePolicy.level(0.5f, 250f, 1_000f), 0.0001f)
    }

    @Test
    fun `tap levels cross the forty percent mode boundary`() {
        assertEquals(
            SimplifiedBrightnessModePolicy.MATE_TAP_LEVEL,
            SimplifiedBrightnessModePolicy.tapLevel(EnvironmentDisplayMode.OBJECT),
            0f,
        )
        assertEquals(
            SimplifiedBrightnessModePolicy.OBJECT_TAP_LEVEL,
            SimplifiedBrightnessModePolicy.tapLevel(EnvironmentDisplayMode.MATE),
            0f,
        )
        assertEquals(
            EnvironmentDisplayMode.MATE,
            SimplifiedBrightnessModePolicy.mode(0.4f, StandModePreference.AUTOMATIC),
        )
        assertEquals(
            EnvironmentDisplayMode.OBJECT,
            SimplifiedBrightnessModePolicy.mode(0.401f, StandModePreference.AUTOMATIC),
        )
    }

    @Test
    fun `endpoints remain automatic until the delayed lock commits`() {
        assertEquals(
            BrightnessAdjustment(1f, StandModePreference.AUTOMATIC),
            SimplifiedBrightnessModePolicy.stabilizedAdjustment(1f, StandModePreference.AUTOMATIC),
        )
        assertEquals(
            BrightnessAdjustment(0f, StandModePreference.AUTOMATIC),
            SimplifiedBrightnessModePolicy.stabilizedAdjustment(0f, StandModePreference.AUTOMATIC),
        )
    }

    @Test
    fun `small reverse movement does not release an endpoint lock`() {
        assertEquals(
            BrightnessAdjustment(1f, StandModePreference.OBJECT),
            SimplifiedBrightnessModePolicy.stabilizedAdjustment(0.96f, StandModePreference.OBJECT),
        )
        assertEquals(
            BrightnessAdjustment(0f, StandModePreference.MATE),
            SimplifiedBrightnessModePolicy.stabilizedAdjustment(0.04f, StandModePreference.MATE),
        )
        assertEquals(
            BrightnessAdjustment(0.94f, StandModePreference.AUTOMATIC),
            SimplifiedBrightnessModePolicy.stabilizedAdjustment(0.94f, StandModePreference.OBJECT),
        )
    }

    @Test
    fun `targetBrightnessForMode clamps high brightness to mate tap level and restores object tap level`() {
        assertEquals(
            SimplifiedBrightnessModePolicy.MATE_TAP_LEVEL,
            SimplifiedBrightnessModePolicy.targetBrightnessForMode(EnvironmentDisplayMode.MATE, 0.8f),
            0f,
        )
        assertEquals(
            SimplifiedBrightnessModePolicy.MATE_TAP_LEVEL,
            SimplifiedBrightnessModePolicy.targetBrightnessForMode(EnvironmentDisplayMode.MATE, 1.0f),
            0f,
        )
        assertEquals(
            SimplifiedBrightnessModePolicy.MATE_TAP_LEVEL,
            SimplifiedBrightnessModePolicy.targetBrightnessForMode(EnvironmentDisplayMode.MATE, 0.401f),
            0f,
        )
        assertEquals(
            0.4f,
            SimplifiedBrightnessModePolicy.targetBrightnessForMode(EnvironmentDisplayMode.MATE, 0.4f),
            0f,
        )
        assertEquals(
            0.2f,
            SimplifiedBrightnessModePolicy.targetBrightnessForMode(EnvironmentDisplayMode.MATE, 0.2f),
            0f,
        )
        assertEquals(
            0f,
            SimplifiedBrightnessModePolicy.targetBrightnessForMode(EnvironmentDisplayMode.MATE, 0f),
            0f,
        )

        assertEquals(
            SimplifiedBrightnessModePolicy.OBJECT_TAP_LEVEL,
            SimplifiedBrightnessModePolicy.targetBrightnessForMode(EnvironmentDisplayMode.OBJECT, 0.35f),
            0f,
        )
        assertEquals(
            SimplifiedBrightnessModePolicy.OBJECT_TAP_LEVEL,
            SimplifiedBrightnessModePolicy.targetBrightnessForMode(EnvironmentDisplayMode.OBJECT, 0f),
            0f,
        )
        assertEquals(
            0.72f,
            SimplifiedBrightnessModePolicy.targetBrightnessForMode(EnvironmentDisplayMode.OBJECT, 0.72f),
            0f,
        )
        assertEquals(
            0.8f,
            SimplifiedBrightnessModePolicy.targetBrightnessForMode(EnvironmentDisplayMode.OBJECT, 0.8f),
            0f,
        )
        assertEquals(
            1f,
            SimplifiedBrightnessModePolicy.targetBrightnessForMode(EnvironmentDisplayMode.OBJECT, 1f),
            0f,
        )
    }

    @Test
    fun `resolvedBrightness prevents system eighty percent brightness from overwriting mate mode`() {
        val mateBrightness = AppBrightnessSystemSyncPolicy.resolvedBrightness(
            systemBrightness = 0.8f,
            environmentMode = EnvironmentDisplayMode.MATE,
        )
        assertEquals(SimplifiedBrightnessModePolicy.MATE_TAP_LEVEL, mateBrightness, 0f)

        val objectBrightness = AppBrightnessSystemSyncPolicy.resolvedBrightness(
            systemBrightness = 0.8f,
            environmentMode = EnvironmentDisplayMode.OBJECT,
        )
        assertEquals(0.8f, objectBrightness, 0f)

        val preservedLowMateBrightness = AppBrightnessSystemSyncPolicy.resolvedBrightness(
            systemBrightness = 0.15f,
            environmentMode = EnvironmentDisplayMode.MATE,
        )
        assertEquals(0.15f, preservedLowMateBrightness, 0f)
    }

    @Test
    fun `reducedDarkBrightness progresses from mate tap level down to zero and stays at zero`() {
        var brightness = SimplifiedBrightnessModePolicy.MATE_TAP_LEVEL
        assertEquals(0.35f, brightness, 0f)

        brightness = SimplifiedBrightnessModePolicy.reducedDarkBrightness(brightness)
        assertEquals(0.30f, brightness, 0.0001f)

        brightness = SimplifiedBrightnessModePolicy.reducedDarkBrightness(brightness)
        assertEquals(0.25f, brightness, 0.0001f)

        brightness = SimplifiedBrightnessModePolicy.reducedDarkBrightness(brightness)
        assertEquals(0.20f, brightness, 0.0001f)

        brightness = SimplifiedBrightnessModePolicy.reducedDarkBrightness(brightness)
        assertEquals(0.15f, brightness, 0.0001f)

        brightness = SimplifiedBrightnessModePolicy.reducedDarkBrightness(brightness)
        assertEquals(0.10f, brightness, 0.0001f)

        brightness = SimplifiedBrightnessModePolicy.reducedDarkBrightness(brightness)
        assertEquals(0.05f, brightness, 0.0001f)

        brightness = SimplifiedBrightnessModePolicy.reducedDarkBrightness(brightness)
        assertEquals(0.00f, brightness, 0f)

        // Stays at 0 while dark
        brightness = SimplifiedBrightnessModePolicy.reducedDarkBrightness(brightness)
        assertEquals(0.00f, brightness, 0f)
    }

    @Test
    fun `reducedDarkBrightness bounds initial levels exceeding mate upper bound to mate tap level before stepping`() {
        assertEquals(
            0.30f,
            SimplifiedBrightnessModePolicy.reducedDarkBrightness(0.80f),
            0.0001f,
        )
        assertEquals(
            0.30f,
            SimplifiedBrightnessModePolicy.reducedDarkBrightness(1.0f),
            0.0001f,
        )
    }

    @Test
    fun `isEligibleForDarkProgressiveReduction strictly requires active automatic mate session without manual adjustments or face down`() {
        assertTrue(
            SimplifiedBrightnessModePolicy.isEligibleForDarkProgressiveReduction(
                isSessionActive = true,
                modePreference = StandModePreference.AUTOMATIC,
                environmentMode = EnvironmentDisplayMode.MATE,
                isAdjustingBrightness = false,
                isFaceDown = false,
                isTelevision = false,
            ),
        )

        // Inactive session
        assertFalse(
            SimplifiedBrightnessModePolicy.isEligibleForDarkProgressiveReduction(
                isSessionActive = false,
                modePreference = StandModePreference.AUTOMATIC,
                environmentMode = EnvironmentDisplayMode.MATE,
                isAdjustingBrightness = false,
                isFaceDown = false,
                isTelevision = false,
            ),
        )

        // Manual fixed mate preference
        assertFalse(
            SimplifiedBrightnessModePolicy.isEligibleForDarkProgressiveReduction(
                isSessionActive = true,
                modePreference = StandModePreference.MATE,
                environmentMode = EnvironmentDisplayMode.MATE,
                isAdjustingBrightness = false,
                isFaceDown = false,
                isTelevision = false,
            ),
        )

        // Manual fixed object preference
        assertFalse(
            SimplifiedBrightnessModePolicy.isEligibleForDarkProgressiveReduction(
                isSessionActive = true,
                modePreference = StandModePreference.OBJECT,
                environmentMode = EnvironmentDisplayMode.MATE,
                isAdjustingBrightness = false,
                isFaceDown = false,
                isTelevision = false,
            ),
        )

        // Object display mode
        assertFalse(
            SimplifiedBrightnessModePolicy.isEligibleForDarkProgressiveReduction(
                isSessionActive = true,
                modePreference = StandModePreference.AUTOMATIC,
                environmentMode = EnvironmentDisplayMode.OBJECT,
                isAdjustingBrightness = false,
                isFaceDown = false,
                isTelevision = false,
            ),
        )

        // Actively dragging brightness slider
        assertFalse(
            SimplifiedBrightnessModePolicy.isEligibleForDarkProgressiveReduction(
                isSessionActive = true,
                modePreference = StandModePreference.AUTOMATIC,
                environmentMode = EnvironmentDisplayMode.MATE,
                isAdjustingBrightness = true,
                isFaceDown = false,
                isTelevision = false,
            ),
        )

        // Face down
        assertFalse(
            SimplifiedBrightnessModePolicy.isEligibleForDarkProgressiveReduction(
                isSessionActive = true,
                modePreference = StandModePreference.AUTOMATIC,
                environmentMode = EnvironmentDisplayMode.MATE,
                isAdjustingBrightness = false,
                isFaceDown = true,
                isTelevision = false,
            ),
        )

        // Television
        assertFalse(
            SimplifiedBrightnessModePolicy.isEligibleForDarkProgressiveReduction(
                isSessionActive = true,
                modePreference = StandModePreference.AUTOMATIC,
                environmentMode = EnvironmentDisplayMode.MATE,
                isAdjustingBrightness = false,
                isFaceDown = false,
                isTelevision = true,
            ),
        )
    }
}
