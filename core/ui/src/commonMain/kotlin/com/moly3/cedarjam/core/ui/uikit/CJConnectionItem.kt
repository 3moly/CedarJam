package com.moly3.cedarjam.core.ui.uikit

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.compositions.LocalWorkspacePath
import vector.Data
import vector.FileAdd
import vector.Tag
import vector.collection.Annotation
import vector.collection.File05
import vector.collection.Note

/**
 * The single source of truth for how a "connection" (a [[wiki link]] target,
 * a backlink, a tag, a row, an annotation …) is presented across the whole app.
 *
 * The visual is type-aware on purpose (the design ask: "карточки с media от
 * контекста; теги как чип-теги; row как книжка/карточка"):
 *  - [Tag]                → a compact coloured chip.
 *  - [Row]                → a media "book/anime" card (cover thumbnail + meta).
 *  - [Heading]            → a quiet, indentable outline row.
 *  - everything else      → a uniform card (type icon + title + context line).
 *
 * Use [CJConnectionItem] for list/card surfaces and [CJTagChip] when you only
 * need the chip in a flow row.
 */
enum class CJConnectionKind { Note, File, Tag, Row, Collection, Annotation, Heading, Unresolved }

private fun CJConnectionKind.icon(): ImageVector = when (this) {
    CJConnectionKind.Note -> Note
    CJConnectionKind.File -> File05
    CJConnectionKind.Tag -> Tag
    CJConnectionKind.Row -> Note
    CJConnectionKind.Collection -> Data
    CJConnectionKind.Annotation -> Annotation
    CJConnectionKind.Heading -> Note
    CJConnectionKind.Unresolved -> FileAdd
}

@Composable
fun CJConnectionItem(
    kind: CJConnectionKind,
    label: String,
    modifier: Modifier = Modifier,
    /** Secondary line: collection name, "File note", "page 3", … */
    sublabel: String? = null,
    /** The source line that contained the link — a one-line context preview. */
    context: String? = null,
    /** Tag colour (and the accent used by chips); falls back to the theme primary. */
    accentColor: Color? = null,
    /** Workspace-relative cover image (e.g. a row's `imgRelativePath`) for media cards. */
    mediaRelativePath: String? = null,
    resolved: Boolean = true,
    /** Outline indentation level (only meaningful for [CJConnectionKind.Heading]). */
    indent: Int = 0,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    when (kind) {
        CJConnectionKind.Tag -> CJTagChip(
            name = label,
            modifier = modifier,
            color = accentColor,
            onClick = onClick,
            trailing = trailing,
        )

        CJConnectionKind.Heading -> HeadingRow(
            text = label,
            indent = indent,
            modifier = modifier,
            onClick = onClick,
        )

        CJConnectionKind.Row -> MediaCard(
            label = label,
            sublabel = sublabel,
            mediaRelativePath = mediaRelativePath,
            fallbackIcon = kind.icon(),
            accentColor = accentColor,
            modifier = modifier,
            onClick = onClick,
            trailing = trailing,
        )

        else -> InfoCard(
            icon = kind.icon(),
            label = label,
            sublabel = sublabel,
            context = context,
            accentColor = accentColor,
            resolved = resolved,
            modifier = modifier,
            onClick = onClick,
            trailing = trailing,
        )
    }
}

/** A coloured tag pill — the one and only tag look across the app. */
@Composable
fun CJTagChip(
    name: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val theme = LocalAppTheme.current
    val accent = color?.takeIf { it != Color.Unspecified } ?: theme.primaryColor
    Row(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.14f))
            .let { if (onClick != null) it.clickable { onClick() } else it }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CJText(text = "#", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        CJText(
            text = name,
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) trailing()
    }
}

@Composable
private fun HeadingRow(
    text: String,
    indent: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val theme = LocalAppTheme.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = (indent * 12).dp)
            .clip(RoundedCornerShape(6.dp))
            .let { if (onClick != null) it.clickable { onClick() } else it }
            .padding(vertical = 4.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(
            painter = rememberVectorPainter(Note),
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            colorFilter = ColorFilter.tint(theme.colors.secondaryFont.copy(alpha = 0.6f)),
        )
        CJText(
            text = text,
            fontSize = 13.sp,
            color = if (indent == 0) theme.colors.primaryFont else theme.colors.secondaryFont,
            fontWeight = if (indent == 0) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A "book/anime" card: leading cover (or icon) + title + meta. */
@Composable
private fun MediaCard(
    label: String,
    sublabel: String?,
    mediaRelativePath: String?,
    fallbackIcon: ImageVector,
    accentColor: Color?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val theme = LocalAppTheme.current
    val accent = accentColor?.takeIf { it != Color.Unspecified } ?: theme.primaryColor
    val workspace = LocalWorkspacePath.current
    NeumorphicShape(
        modifier = modifier.fillMaxWidth().height(76.dp),
        buttonShape = RoundedCornerShape(12.dp),
        content = { _ ->
            Row(
                modifier = Modifier.fillMaxSize().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(46.dp)
                        .height(60.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!mediaRelativePath.isNullOrBlank() && workspace.isNotBlank()) {
                        AsyncImage(
                            model = "$workspace/$mediaRelativePath",
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Image(
                            painter = rememberVectorPainter(fallbackIcon),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            colorFilter = ColorFilter.tint(accent),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    CJText(
                        text = label,
                        fontSize = 14.sp,
                        color = theme.colors.primaryFont,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!sublabel.isNullOrBlank()) {
                        CJText(
                            text = sublabel,
                            fontSize = 11.sp,
                            color = theme.colors.secondaryFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (trailing != null) trailing()
            }
        },
        onClick = onClick,
    )
}

/** The uniform card for notes, files, collections, annotations and missing links. */
@Composable
private fun InfoCard(
    icon: ImageVector,
    label: String,
    sublabel: String?,
    context: String?,
    accentColor: Color?,
    resolved: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val theme = LocalAppTheme.current
    val accent = accentColor?.takeIf { it != Color.Unspecified } ?: theme.primaryColor
    val iconTint = if (resolved) accent else theme.colors.secondaryFont.copy(alpha = 0.5f)
    val titleColor = if (resolved) theme.colors.primaryFont else theme.colors.primaryFont.copy(alpha = 0.5f)
    NeumorphicShape(
        modifier = modifier.fillMaxWidth(),
        buttonShape = RoundedCornerShape(12.dp),
        content = { _ ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconTint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = rememberVectorPainter(icon),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        colorFilter = ColorFilter.tint(iconTint),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    CJText(
                        text = label,
                        fontSize = 13.sp,
                        color = titleColor,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val secondary = context?.takeIf { it.isNotBlank() } ?: sublabel
                    if (!secondary.isNullOrBlank()) {
                        CJText(
                            text = secondary,
                            fontSize = 11.sp,
                            color = theme.colors.secondaryFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (trailing != null) trailing()
            }
        },
        onClick = onClick,
    )
}
