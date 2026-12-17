package com.eyadmkv.mawja.feature.favorites

import kotlin.math.roundToInt

/**
 * Where a dragged row lands: its own index plus how many row heights it travelled, kept inside the
 * list. The repository rewrites every position from the resulting order, so this only has to pick
 * the destination.
 */
fun dragTarget(index: Int, rowHeights: Float, lastIndex: Int): Int {
    if (lastIndex < 0) return 0
    return (index + rowHeights.roundToInt()).coerceIn(0, lastIndex)
}
