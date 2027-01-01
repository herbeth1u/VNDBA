package org.vndba.domain.designsystem.page

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.vndba.core.media.NetworkImage
import org.vndba.domain.designsystem.message.UiText
import org.vndba.domain.designsystem.message.asString
import org.vndba.domain.designsystem.preview.PreviewSurface

private val FactLabelWidth = 120.dp
private val LinkGap = 6.dp
private val LinkShape = RoundedCornerShape(8.dp)
private val PortraitShape = RoundedCornerShape(12.dp)

/** A label and its value, side by side, or one above the other on a narrow page. TalkBack reads them together. */
@Composable
fun FactRow(
    fact: FactUi,
    isNarrow: Boolean,
    modifier: Modifier = Modifier,
) {
    val rowModifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
    if (isNarrow) {
        Column(modifier = rowModifier) {
            FactLabel(fact.label)
            FactValue(fact.value)
        }
    } else {
        Row(modifier = rowModifier) {
            FactLabel(fact.label, Modifier.width(FactLabelWidth * LocalDensity.current.fontScale))
            FactValue(fact.value, Modifier.weight(1f))
        }
    }
}

@Composable
private fun FactLabel(
    label: UiText,
    modifier: Modifier = Modifier,
) = Text(
    text = label.asString(),
    modifier = modifier,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    style = MaterialTheme.typography.bodyMedium,
)

@Composable
private fun FactValue(
    value: UiText,
    modifier: Modifier = Modifier,
) = Text(text = value.asString(), modifier = modifier, style = MaterialTheme.typography.bodyMedium)

/** The external links of a page. */
@Composable
fun LinkButtons(
    links: ImmutableList<LinkUi>,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(LinkGap),
        verticalArrangement = Arrangement.spacedBy(LinkGap),
    ) {
        links.forEach { LinkButton(it, onOpenLink) }
    }
}

@Composable
private fun LinkButton(
    link: LinkUi,
    onOpenLink: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text = link.text,
        modifier =
            Modifier
                .clip(LinkShape)
                .border(1.dp, scheme.outline, LinkShape)
                .clickable(role = Role.Button) { onOpenLink(link.url) }
                .padding(horizontal = 12.dp, vertical = 8.dp),
        color = scheme.primary,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
        style = MaterialTheme.typography.labelLarge,
    )
}

/** The image of a character, cut at its bottom when it is high. The caller names it for TalkBack. */
@Composable
fun Portrait(
    portrait: PortraitUi?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .size(width = 140.dp, height = 168.dp)
                .clip(PortraitShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        portrait?.let {
            NetworkImage(it.url, it.isHidden, Modifier.matchParentSize(), alignment = Alignment.TopCenter)
        }
    }
}

@PreviewLightDark
@Composable
private fun PagePartsPreview() {
    PreviewSurface {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val fact = FactUi(UiText.Plain("Measurements"), UiText.Plain("83-57-82 cm"))
            Portrait(portrait = null)
            FactRow(fact, isNarrow = false)
            FactRow(fact, isNarrow = true)
            LinkButtons(persistentListOf(LinkUi("Official website", ""), LinkUi("Steam", "")), onOpenLink = {})
        }
    }
}
