package com.capyreader.app.common

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Capy Reader B: size of the square image shown beside an article's title, set with a
 * slider in place of the small and medium previews.
 */
object InlineImageSize {
    /** Slider steps, in dp */
    val steps = listOf(48, 56, 64, 72, 80, 88, 96, 104)

    /** Stored before the slider is first used: the size then follows the old preview choice */
    const val UNSET = 0

    val default: Dp = 84.dp

    fun resolve(stored: Int, imagePreview: ImagePreview): Dp = when {
        stored > 0 -> stored.dp
        imagePreview == ImagePreview.SMALL -> 56.dp
        else -> default
    }

    fun nearestStep(size: Dp): Int = steps.indices.minBy { abs(steps[it] - size.value) }
}
