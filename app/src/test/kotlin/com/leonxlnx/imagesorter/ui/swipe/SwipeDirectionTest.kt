package com.leonxlnx.imagesorter.ui.swipe

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SwipeDirectionTest {
    @Test fun shortDiagonalDoesNotCommit() {
        assertNull(swipeDirection(-95f, 95f, 96f))
    }

    @Test fun dominantAxisDeterminesOperation() {
        assertEquals(SwipeDirection.Left, swipeDirection(-96f, 10f, 96f))
        assertEquals(SwipeDirection.Right, swipeDirection(130f, -110f, 96f))
        assertEquals(SwipeDirection.Up, swipeDirection(-120f, -130f, 96f))
        assertEquals(SwipeDirection.Down, swipeDirection(0f, 96f, 96f))
    }
}
