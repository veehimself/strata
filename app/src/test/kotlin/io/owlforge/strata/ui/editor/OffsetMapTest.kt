package io.owlforge.strata.ui.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class OffsetMapTest {

    @Test
    fun noHiddenRangesIsIdentity() {
        val m = OffsetMap(5, emptyList())
        for (i in 0..5) {
            assertEquals(i, m.toTransformed(i))
            assertEquals(i, m.toOriginal(i))
        }
        assertEquals("hello", m.filter("hello"))
    }

    @Test
    fun hidesAHeadingPrefix() {
        val m = OffsetMap(5, listOf(0 until 3))
        assertEquals("hi", m.filter("## hi"))
        assertEquals(2, m.transformedLength)
        assertEquals(0, m.toTransformed(0))
        assertEquals(0, m.toTransformed(3))
        assertEquals(1, m.toTransformed(4))
        assertEquals(2, m.toTransformed(5))
        assertEquals(3, m.toOriginal(0))
        assertEquals(4, m.toOriginal(1))
        assertEquals(5, m.toOriginal(2))
    }

    @Test
    fun hidesBothEndsOfBold() {
        val m = OffsetMap(6, listOf(0 until 2, 4 until 6))
        assertEquals("ab", m.filter("**ab**"))
        assertEquals(0, m.toTransformed(2))
        assertEquals(2, m.toTransformed(4))
        assertEquals(2, m.toTransformed(6))
        assertEquals(2, m.toOriginal(0))
        assertEquals(6, m.toOriginal(2))
    }

    @Test
    fun overlappingRangesAreMerged() {
        val m = OffsetMap(6, listOf(0 until 3, 2 until 4))
        assertEquals("ef", m.filter("abcdef"))
        assertEquals(2, m.transformedLength)
    }

    @Test
    fun offsetsNeverMoveBackwards() {
        val m = OffsetMap(10, listOf(1 until 3, 6 until 8))
        for (i in 0 until 10) {
            assert(m.toTransformed(i) <= m.toTransformed(i + 1))
        }
        for (t in 0 until m.transformedLength) {
            assert(m.toOriginal(t) <= m.toOriginal(t + 1))
        }
    }
}
