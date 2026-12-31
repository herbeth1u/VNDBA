@file:Suppress("TooManyFunctions") // One function per part of the text.

package org.vndba.domain.designsystem.text

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.vndba.domain.designsystem.R

/** The button of a spoiler has the look of a `ChoiceChip`: selected when it hides the passage. */
private const val HIDE_BACKGROUND_ALPHA = 0.24f
private const val HIDE_BORDER_ALPHA = 0.8f
private const val SHOW_BORDER_ALPHA = 0.5f

private val ButtonShape = RoundedCornerShape(8.dp)
private val ButtonBorder = 1.dp
private val ButtonPadding = 8.dp
private val ButtonMargin = 2.dp
private val ButtonHeight = 24.sp

/** A label that is measured at its exact width can wrap after a rounding. */
private val LabelSlack = 1.dp

/** The buttons of two lines never touch. */
private val SpoilerLineHeight = 26.sp

private val PassagePadding = 4.dp
private val PassageCorner = 6.dp

/**
 * Draws [text] with its styles and its links. Each spoiler has a button that shows it and hides it again:
 * [areSpoilersShown] is only the start. The text of a hidden spoiler is not on the screen.
 */
@Suppress("LongParameterList") // The signature is the contract of lot LP, block 2.
@Composable
fun FormattedText(
    text: FormattedTextUi,
    areSpoilersShown: Boolean,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    onShowSpoiler: () -> Unit = {},
    onTextLayout: (TextLayoutResult) -> Unit = {},
) {
    var toggled by rememberSaveable(text, areSpoilersShown) { mutableStateOf(listOf<Int>()) }
    val spoilers = text.passages.indices.filter { text.passages[it].isSpoiler }
    val shown = spoilers.filter { (it in toggled) != areSpoilersShown }
    val colorScheme = MaterialTheme.colorScheme
    val openLink by rememberUpdatedState(onOpenLink)
    // A new string is never equal to the last one, because of its listeners: it would be laid out again each time.
    val content = remember(text, shown, colorScheme) { contentOf(text, shown, colorScheme) { openLink(it) } }
    // Read by the drawing only: a composition that reads it starts again after each layout, without end.
    val layout = remember { mutableStateOf<TextLayoutResult?>(null) }
    val buttons =
        spoilers.associate { index ->
            val isShown = index in shown
            buttonId(index, isShown) to
                spoilerButton(isShown) {
                    toggled = if (index in toggled) toggled - index else toggled + index
                    if (!isShown) onShowSpoiler()
                }
        }
    val style = MaterialTheme.typography.bodyMedium
    Text(
        text = content.string,
        modifier = modifier.passageBackgrounds(content.shownSpoilers, layout, colorScheme.surfaceContainerHighest),
        color = colorScheme.onSurface,
        overflow = TextOverflow.Ellipsis,
        maxLines = maxLines,
        inlineContent = buttons,
        onTextLayout = {
            layout.value = it
            onTextLayout(it)
        },
        style = if (spoilers.isEmpty()) style else style.copy(lineHeight = SpoilerLineHeight),
    )
}

/** The text on the screen, and where the passages of the shown spoilers are in it. */
private class FormattedContent(
    val string: AnnotatedString,
    val shownSpoilers: List<TextRange>,
)

/** The width of a placeholder follows its label, so each of the two buttons has its own identifier. */
private fun buttonId(
    index: Int,
    isShown: Boolean,
): String = if (isShown) "hide$index" else "show$index"

private fun contentOf(
    text: FormattedTextUi,
    shown: List<Int>,
    colorScheme: ColorScheme,
    onOpenLink: (String) -> Unit,
): FormattedContent {
    val shownSpoilers = mutableListOf<TextRange>()
    val string =
        buildAnnotatedString {
            text.passages.forEachIndexed { index, passage ->
                val isShown = index in shown
                if (passage.isSpoiler) appendInlineContent(buttonId(index, isShown), alternateText = " ")
                if (isShown) append(' ')
                val start = length
                if (isShown || !passage.isSpoiler) passage.runs.forEach { appendRun(it, colorScheme, onOpenLink) }
                if (isShown) shownSpoilers += TextRange(start, length)
            }
        }
    return FormattedContent(string, shownSpoilers)
}

private fun AnnotatedString.Builder.appendRun(
    run: TextRunUi,
    colorScheme: ColorScheme,
    onOpenLink: (String) -> Unit,
) {
    val link = run.link
    withStyle(run.spanStyle(colorScheme)) {
        if (link == null) {
            append(run.text)
        } else {
            // The decoration of a link replaces the one of its run: it keeps the strikethrough.
            val decoration = decorationOf(run.styles + TextStyleUi.Underline)
            val linkStyles = TextLinkStyles(SpanStyle(color = colorScheme.primary, textDecoration = decoration))
            withLink(LinkAnnotation.Clickable(link, linkStyles) { onOpenLink(link) }) { append(run.text) }
        }
    }
}

private fun TextRunUi.spanStyle(colorScheme: ColorScheme): SpanStyle {
    val isQuote = TextStyleUi.Quote in styles
    return SpanStyle(
        color = if (isQuote) colorScheme.onSurfaceVariant else Color.Unspecified,
        fontWeight = if (TextStyleUi.Bold in styles) FontWeight.Bold else null,
        fontStyle = if (isQuote || TextStyleUi.Italic in styles) FontStyle.Italic else null,
        fontFamily = if (TextStyleUi.Code in styles) FontFamily.Monospace else null,
        textDecoration = decorationOf(styles),
    )
}

private fun decorationOf(styles: Set<TextStyleUi>): TextDecoration? {
    val decorations =
        listOfNotNull(
            TextDecoration.Underline.takeIf { TextStyleUi.Underline in styles },
            TextDecoration.LineThrough.takeIf { TextStyleUi.Strikethrough in styles },
        )
    return if (decorations.isEmpty()) null else TextDecoration.combine(decorations)
}

/** The button of a spoiler that [isShown] or not, as wide as its label. */
@Composable
private fun spoilerButton(
    isShown: Boolean,
    onClick: () -> Unit,
): InlineTextContent {
    val label = stringResource(if (isShown) R.string.ds_hide_spoiler else R.string.ds_show_spoiler)
    val labelWidth =
        rememberTextMeasurer()
            .measure(
                label,
                MaterialTheme.typography.labelMedium,
                maxLines = 1,
            ).size.width
    val width =
        with(LocalDensity.current) {
            (labelWidth.toDp() + LabelSlack + ButtonPadding * 2 + ButtonMargin * 2).toSp()
        }
    return InlineTextContent(Placeholder(width, ButtonHeight, PlaceholderVerticalAlign.Center)) {
        SpoilerButton(label, isShown, onClick)
    }
}

@Composable
private fun SpoilerButton(
    label: String,
    isShown: Boolean,
    onClick: () -> Unit,
) {
    val color = MaterialTheme.colorScheme.error
    val borderAlpha = if (isShown) HIDE_BORDER_ALPHA else SHOW_BORDER_ALPHA
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = ButtonMargin)
                .clip(ButtonShape)
                .background(if (isShown) color.copy(alpha = HIDE_BACKGROUND_ALPHA) else Color.Transparent)
                .border(ButtonBorder, color.copy(alpha = borderAlpha), ButtonShape)
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = color, maxLines = 1, style = MaterialTheme.typography.labelMedium)
    }
}

/** Draws one shape behind each of the [passages], once the text is laid out. */
private fun Modifier.passageBackgrounds(
    passages: List<TextRange>,
    layout: State<TextLayoutResult?>,
    color: Color,
): Modifier =
    drawWithCache {
        val padding = PassagePadding.toPx()
        val result = layout.value
        val shapes =
            if (result == null) {
                emptyList()
            } else {
                // The last layout can be the one of a shorter text.
                passages.filter { it.end <= result.layoutInput.text.length }.map { result.shapeOf(it, padding) }
            }
        val paint =
            Paint().apply {
                this.color = color
                pathEffect = PathEffect.cornerPathEffect(PassageCorner.toPx())
            }
        onDrawBehind {
            drawIntoCanvas { canvas -> shapes.forEach { canvas.drawPath(it, paint) } }
        }
    }

/** The lines of [passage] in one path, each from its first to its last visible character. */
private fun TextLayoutResult.shapeOf(
    passage: TextRange,
    padding: Float,
): Path {
    val shape = Path()
    if (passage.collapsed) return shape
    for (line in getLineForOffset(passage.start)..getLineForOffset(passage.end - 1)) {
        val bounds = boundsOf(passage, line) ?: continue
        val rectangle = Path().apply { addRect(bounds.inflateWidth(padding)) }
        shape.op(shape, rectangle, PathOperation.Union)
    }
    return shape
}

/** Null when [passage] has no visible character on [line]. */
private fun TextLayoutResult.boundsOf(
    passage: TextRange,
    line: Int,
): Rect? {
    val offsets = maxOf(passage.start, getLineStart(line))..<minOf(passage.end, getLineEnd(line, visibleEnd = true))
    val text = layoutInput.text
    val first = offsets.firstOrNull { !text[it].isWhitespace() } ?: return null
    val last = offsets.last { !text[it].isWhitespace() }
    val start = getBoundingBox(first)
    val end = getBoundingBox(last)
    return Rect(
        left = minOf(start.left, end.left),
        top = getLineTop(line),
        right = maxOf(start.right, end.right),
        bottom = getLineBottom(line),
    )
}

private fun Rect.inflateWidth(delta: Float) = Rect(left - delta, top, right + delta, bottom)
