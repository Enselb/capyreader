package com.capyreader.app.ui.articles.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

data class WrappedParagraph(
    val text: String,
    val style: TextStyle,
    val maxLines: Int = Int.MAX_VALUE,
    // May use more than [maxLines] lines when they all fit beside the image
    val fillBeside: Boolean = false,
)

/**
 * Capy Reader B: lays out paragraphs beside a square image on the start side, then
 * continues them at full width below it, like text floated around a picture.
 *
 * Compose can't flow text around a shape, so each paragraph is measured at the width
 * left next to the image, the lines that fit beside it are kept there, and the rest of
 * the text starts a new [Text] below the image.
 */
@Composable
fun TextAroundImage(
    image: @Composable () -> Unit,
    imageSize: Dp,
    paragraphs: List<WrappedParagraph>,
    modifier: Modifier = Modifier,
    imageSpacing: Dp = 12.dp,
    paragraphSpacing: Dp = 4.dp,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val imagePx = with(density) { imageSize.roundToPx() }
        val besideWidth = (constraints.maxWidth - imagePx - with(density) { imageSpacing.roundToPx() })
            .coerceAtLeast(0)
        val paragraphSpacingPx = with(density) { paragraphSpacing.roundToPx() }

        // The text moves up by this much so the top of its first capitals lines up with
        // the top of the image, which stays where it is.
        val firstStyle = paragraphs.firstOrNull()?.style
        val textShift = remember(firstStyle, density) {
            firstStyle?.let { capitalsTop(measurer, it, density) } ?: 0
        }

        val split = remember(paragraphs, besideWidth, imagePx, textShift, paragraphSpacingPx, density) {
            splitAroundImage(
                measurer = measurer,
                paragraphs = paragraphs,
                besideWidth = besideWidth,
                imageHeight = imagePx + textShift,
                paragraphSpacing = paragraphSpacingPx,
            )
        }

        Column(
            Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)

                layout(placeable.width, (placeable.height - textShift).coerceAtLeast(0)) {
                    placeable.place(0, -textShift)
                }
            }
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(imageSpacing)) {
                Box(Modifier.padding(top = with(density) { textShift.toDp() })) {
                    image()
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(paragraphSpacing),
                    modifier = Modifier.weight(1f),
                ) {
                    split.beside.forEach { ParagraphText(it) }
                }
            }
            split.below.forEachIndexed { index, paragraph ->
                if (index > 0 || !split.continuesBelow) {
                    Spacer(Modifier.height(paragraphSpacing))
                }
                ParagraphText(paragraph)
            }
        }
    }
}

@Composable
private fun ParagraphText(paragraph: WrappedParagraph) {
    Text(
        text = paragraph.text,
        style = paragraph.style,
        maxLines = paragraph.maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
    )
}

// Cap height of Roboto, the app's text font, as a share of the font size
private const val CAP_HEIGHT = 0.711f

/** Distance from the top of a line of text to the top of its capitals, in px */
private fun capitalsTop(
    measurer: TextMeasurer,
    style: TextStyle,
    density: Density,
): Int {
    if (!style.fontSize.isSp) {
        return 0
    }

    val baseline = measurer.measure(text = "H", style = style).firstBaseline
    val capHeight = with(density) { style.fontSize.toPx() } * CAP_HEIGHT

    return (baseline - capHeight).roundToInt().coerceAtLeast(0)
}

internal data class ImageWrapSplit(
    val beside: List<WrappedParagraph>,
    val below: List<WrappedParagraph>,
    /** The first paragraph below the image is the rest of one that started beside it */
    val continuesBelow: Boolean,
)

internal fun splitAroundImage(
    measurer: TextMeasurer,
    paragraphs: List<WrappedParagraph>,
    besideWidth: Int,
    imageHeight: Int,
    paragraphSpacing: Int,
): ImageWrapSplit {
    val beside = mutableListOf<WrappedParagraph>()
    val below = mutableListOf<WrappedParagraph>()
    var continuesBelow = false
    var remaining = imageHeight

    paragraphs.forEach { paragraph ->
        val available = remaining - if (beside.isEmpty()) 0 else paragraphSpacing

        if (below.isNotEmpty() || besideWidth <= 0 || available <= 0) {
            below.add(paragraph)
            return@forEach
        }

        val layout = measurer.measure(
            text = paragraph.text,
            style = paragraph.style,
            constraints = Constraints(maxWidth = besideWidth),
        )
        // A line goes beside the image when it starts there, even if it ends a little
        // below it: the text under the image then follows at the same line spacing.
        val startingBeside = linesStartingWithin(layout, available)
        val maxLines = if (paragraph.fillBeside) {
            maxOf(paragraph.maxLines, startingBeside)
        } else {
            paragraph.maxLines
        }
        val besideLines = minOf(startingBeside, maxLines)

        when {
            besideLines == 0 -> below.add(paragraph)

            besideLines == layout.lineCount || besideLines == maxLines -> {
                beside.add(paragraph.copy(maxLines = besideLines))
                remaining = available - layout.getLineBottom(besideLines - 1).toInt()
            }

            else -> {
                val end = layout.getLineEnd(besideLines - 1)
                val rest = paragraph.text.substring(end).trimStart()

                beside.add(
                    paragraph.copy(
                        text = paragraph.text.substring(0, end).trimEnd(),
                        maxLines = besideLines,
                    )
                )
                remaining = 0

                if (rest.isNotEmpty()) {
                    continuesBelow = true
                    below.add(
                        paragraph.copy(
                            text = rest,
                            maxLines = if (maxLines == Int.MAX_VALUE) {
                                Int.MAX_VALUE
                            } else {
                                maxLines - besideLines
                            },
                        )
                    )
                }
            }
        }
    }

    return ImageWrapSplit(beside = beside, below = below, continuesBelow = continuesBelow)
}

private fun linesStartingWithin(layout: TextLayoutResult, height: Int): Int {
    var lines = 0

    while (lines < layout.lineCount && layout.getLineTop(lines) < height) {
        lines++
    }

    return lines
}
