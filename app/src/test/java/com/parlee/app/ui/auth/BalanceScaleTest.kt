package com.parlee.app.ui.auth

import com.parlee.app.ui.auth.BalanceScale.tiltDegrees
import org.junit.Assert.assertEquals
import org.junit.Test

class BalanceScaleTest {

    @Test fun equalPointsKeepTheBeamLevel() {
        assertEquals(0f, tiltDegrees(left = 25, right = 25), 0.001f)
    }

    @Test fun heavierRightTiltsClockwiseInProportionToTheDifference() {
        // 30 pts de diferença em 50 pts no total: 60% da inclinação máxima.
        assertEquals(0.6f * BalanceScale.MAX_TILT_DEGREES, tiltDegrees(left = 10, right = 40), 0.001f)
    }

    @Test fun heavierLeftTiltsCounterClockwise() {
        assertEquals(-tiltDegrees(left = 10, right = 40), tiltDegrees(left = 40, right = 10), 0.001f)
    }

    @Test fun anEmptySideReachesTheMaximumTilt() {
        assertEquals(BalanceScale.MAX_TILT_DEGREES, tiltDegrees(left = 0, right = 40), 0.001f)
    }

    @Test fun noPointsOrNegativePointsKeepTheBeamLevel() {
        assertEquals(0f, tiltDegrees(left = 0, right = 0), 0.001f)
        assertEquals(0f, tiltDegrees(left = -5, right = -5), 0.001f)
        assertEquals(BalanceScale.MAX_TILT_DEGREES, tiltDegrees(left = -10, right = 40), 0.001f)
    }
}
