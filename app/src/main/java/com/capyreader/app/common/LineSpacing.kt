package com.capyreader.app.common

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import kotlin.math.abs

/**
 * Capy Reader B: line spacing of article titles and summaries in the list, as a
 * percentage of the theme's line height. Set with a slider.
 */
object LineSpacing {
    /** Slider steps, in percent */
    val steps = listOf(85, 90, 95, 100, 110, 120, 130)

    const val DEFAULT = 100

    fun nearestStep(percent: Int): Int = steps.indices.minBy { abs(steps[it] - percent) }
}

fun TextUnit.withLineSpacing(percent: Int): TextUnit =
    if (isSpecified && percent != LineSpacing.DEFAULT) this * (percent / 100f) else this

fun TextStyle.withLineSpacing(percent: Int): TextStyle =
    if (percent == LineSpacing.DEFAULT) this else copy(lineHeight = lineHeight.withLineSpacing(percent))
