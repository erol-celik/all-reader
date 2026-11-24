package com.erol.allreader.engine.page

import org.junit.Assert.assertEquals
import org.junit.Test

class ReflowFontSizeTest {
    @Test fun stepMovesByDelta() = assertEquals(13f, ReflowFontSize.step(12f, 1f), 0f)

    @Test fun stepNeverGoesBelowMin() {
        assertEquals(ReflowFontSize.MIN, ReflowFontSize.step(ReflowFontSize.MIN, -1f), 0f)
        assertEquals(ReflowFontSize.MIN, ReflowFontSize.step(12f, -100f), 0f)
    }

    @Test fun stepNeverGoesAboveMax() =
        assertEquals(ReflowFontSize.MAX, ReflowFontSize.step(ReflowFontSize.MAX, 1f), 0f)

    @Test fun defaultIsInsideRange() =
        assertEquals(ReflowFontSize.DEFAULT, ReflowFontSize.step(ReflowFontSize.DEFAULT, 0f), 0f)
}
