package com.leonxlnx.imagesorter.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CopyCheckTest {
    @Test fun acceptsLargeCompleteFile() {
        val bytes = 5L shl 30
        assertTrue(completeCopy(bytes, bytes, bytes))
    }

    @Test fun rejectsEmptyOrUnknownSizes() {
        assertFalse(completeCopy(0, 0, 0))
        assertFalse(completeCopy(-1, 20, 20))
        assertFalse(completeCopy(null, 20, 20))
        assertFalse(completeCopy(20, 20, null))
    }

    @Test fun rejectsShortReadsAndWrites() {
        assertFalse(completeCopy(100, 80, 80))
        assertFalse(completeCopy(100, 100, 80))
    }
}
