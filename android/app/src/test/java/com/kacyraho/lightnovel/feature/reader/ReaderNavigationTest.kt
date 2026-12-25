package com.kacyraho.lightnovel.feature.reader

import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderNavigationTest {
    @Test
    fun sparseIndicesUseRealNeighbours() {
        val middle = chapterNeighbors(listOf(5, 1, 2), 2)
        assertEquals(2, middle.position)
        assertEquals(3, middle.total)
        assertEquals(1, middle.previous)
        assertEquals(5, middle.next)

        val first = chapterNeighbors(listOf(1, 2, 5), 1)
        assertEquals(null, first.previous)
        assertEquals(2, first.next)

        val last = chapterNeighbors(listOf(1, 2, 5), 5)
        assertEquals(2, last.previous)
        assertEquals(null, last.next)
        assertEquals(3, last.position)
    }

    @Test
    fun missingCurrentHasNoNeighbours() {
        val result = chapterNeighbors(listOf(1, 2, 5), 3)
        assertEquals(0, result.position)
        assertEquals(3, result.total)
        assertEquals(null, result.previous)
        assertEquals(null, result.next)
    }
}
