package com.vincenthzr.locationspoofer.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingBottomBarMathTest {

    @Test
    fun metricsMatchOriginalLiquidGlassDimensions() {
        assertEquals(64.dp, FloatingBottomBarMetrics.BarHeight)
        assertEquals(4.dp, FloatingBottomBarMetrics.InnerPadding)
        assertEquals(56.dp, FloatingBottomBarMetrics.IndicatorHeight)
        assertEquals(76.dp, FloatingBottomBarMetrics.SlotWidth)
        assertEquals(312.dp, FloatingBottomBarMetrics.dockWidth(4))
        assertEquals(22.dp, FloatingBottomBarMetrics.IconSize)
    }

    @Test
    fun logicalXAndIndexMappingSupportLtrAndRtl() {
        val innerWidth = 304f
        val slotWidth = 76f

        // LTR: x=10 -> tab 0, x=290 -> tab 3
        val ltrStart = FloatingBottomBarMath.toLogicalX(10f, innerWidth, isLtr = true)
        val ltrEnd = FloatingBottomBarMath.toLogicalX(290f, innerWidth, isLtr = true)
        assertEquals(0, FloatingBottomBarMath.indexForLogicalX(ltrStart, slotWidth, 4))
        assertEquals(3, FloatingBottomBarMath.indexForLogicalX(ltrEnd, slotWidth, 4))

        // RTL: physical right (x=290) -> tab 0, physical left (x=10) -> tab 3
        val rtlStart = FloatingBottomBarMath.toLogicalX(290f, innerWidth, isLtr = false)
        val rtlEnd = FloatingBottomBarMath.toLogicalX(10f, innerWidth, isLtr = false)
        assertEquals(0, FloatingBottomBarMath.indexForLogicalX(rtlStart, slotWidth, 4))
        assertEquals(3, FloatingBottomBarMath.indexForLogicalX(rtlEnd, slotWidth, 4))
    }

    @Test
    fun lensPositionAppliesRubberBandBeyondEdges() {
        val slotWidth = 76f
        val leftOvershoot = FloatingBottomBarMath.lensPositionForLogicalX(-100f, slotWidth, 4)
        val rightOvershoot = FloatingBottomBarMath.lensPositionForLogicalX(450f, slotWidth, 4)

        assertTrue("Left overshoot should be negative and bounded", leftOvershoot < 0f && leftOvershoot > -0.35f)
        assertTrue("Right overshoot should exceed lastIndex and be bounded", rightOvershoot > 3f && rightOvershoot < 3.35f)
    }

    @Test
    fun flingProjectionAdvancesAtMostOneTabAndClamps() {
        val slotWidth = 76f
        // Fast fling right from tab 1 -> projects to tab 2 (never skips straight to 3)
        val fastRight = FloatingBottomBarMath.projectFlingIndex(
            currentLensPos = 1.1f,
            logicalVelocityX = 2500f,
            slotWidthPx = slotWidth,
            anchorIndex = 1,
            tabsCount = 4
        )
        assertEquals(2, fastRight)

        // Fast fling left from tab 0 -> clamped to 0
        val fastLeftEdge = FloatingBottomBarMath.projectFlingIndex(
            currentLensPos = 0.0f,
            logicalVelocityX = -2500f,
            slotWidthPx = slotWidth,
            anchorIndex = 0,
            tabsCount = 4
        )
        assertEquals(0, fastLeftEdge)
    }

    @Test
    fun indicatorScaleStaysConsistentAcrossBothStyles() {
        assertEquals(1f, FloatingBottomBarMath.computeIndicatorScaleX(0f, 0f), 0.0001f)
        assertEquals(1f, FloatingBottomBarMath.computeIndicatorScaleY(0f, 0f), 0.0001f)

        val pressedX = FloatingBottomBarMath.computeIndicatorScaleX(1f, 0.1f)
        val pressedY = FloatingBottomBarMath.computeIndicatorScaleY(1f, 0.1f)
        assertTrue(pressedX > 1.12f)
        assertTrue(pressedY > 1.0f && pressedY < 1.12f)
    }
}
