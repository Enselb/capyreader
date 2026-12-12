package com.capyreader.app.ui.articles.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class WrappedParagraph(
    val text: String,
    val style: TextStyle,
    val maxLines: Int = Int.MAX_VALUE,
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

        val split = remember(paragraphs, besideWidth, imagePx, paragraphSpacingPx, density) {
            splitAroundImage(
                measurer = measurer,
                paragraphs = paragraphs,
                besideWidth = besideWidth,
                imageHeight = imagePx,
                paragraphSpacing = paragraphSpacingPx,
            )
        }

        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(imageSpacing)) {
                image()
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
            maxLines = paragraph.maxLines,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = besideWidth),
        )
        val fit = linesThatFit(layout, available)

        when {
            fit == layout.lineCount -> {
                beside.add(paragraph)
                remaining = available - layout.size.height
            }

            fit == 0 -> below.add(paragraph)

            else -> {
                val end = layout.getLineEnd(fit - 1)
                val rest = paragraph.text.substring(end).trimStart()

                beside.add(paragraph.copy(text = paragraph.text.substring(0, end).trimEnd(), maxLines = fit))

                if (rest.isNotEmpty()) {
                    continuesBelow = below.isEmpty()
                    below.add(
                        paragraph.copy(
                            text = rest,
                            maxLines = if (paragraph.maxLines == Int.MAX_VALUE) {
                                Int.MAX_VALUE
                            } else {
                                paragraph.maxLines - fit
                            },
                        )
                    )
                }
            }
        }
    }

    return ImageWrapSplit(beside = beside, below = below, continuesBelow = continuesBelow)
}

private fun linesThatFit(layout: TextLayoutResult, height: Int): Int {
    var lines = 0

    while (lines < layout.lineCount && layout.getLineBottom(lines) <= height) {
        lines++
    }

    return lines
}
