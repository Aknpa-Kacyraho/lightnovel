package com.kacyraho.lightnovel.feature.reader

internal data class ChapterNeighbors(
    val position: Int,
    val total: Int,
    val previous: Int?,
    val next: Int?,
)

/**
 * Finds the real previous/next chapter index and 1-based position in sparse
 * chapter lists. Missing current index yields no neighbours.
 */
internal fun chapterNeighbors(chapterIndices: List<Int>, current: Int): ChapterNeighbors {
    val ordered = chapterIndices.sorted()
    val position = ordered.indexOf(current)
    if (position < 0) return ChapterNeighbors(0, ordered.size, null, null)
    return ChapterNeighbors(
        position = position + 1,
        total = ordered.size,
        previous = ordered.getOrNull(position - 1),
        next = ordered.getOrNull(position + 1),
    )
}
