package com.capyreader.app.common

import kotlin.math.abs

/**
 * Capy Reader B: height of each row in the feed list of the side menu, in dp.
 * The original rows are 56 dp high. Set with a slider.
 */
object FeedListSpacing {
    /** Slider steps, in dp */
    val steps = listOf(32, 36, 40, 44, 48, 52, 56)

    const val DEFAULT = 44

    fun nearestStep(height: Int): Int = steps.indices.minBy { abs(steps[it] - height) }
}
