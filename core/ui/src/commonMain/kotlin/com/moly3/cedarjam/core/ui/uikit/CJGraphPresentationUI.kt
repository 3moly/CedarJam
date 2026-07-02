package com.moly3.cedarjam.core.ui.uikit

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import com.moly3.cedarjam.core.domain.model.node.ObsidianGraphPresentation
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import vector.CloseSM
import vector.TrashEmpty

/**
 * A single connection on a node page (tags, backlinks, …). Rendered through the
 * shared [CJConnectionItem] so it looks identical to connections everywhere else:
 * tags become chips, rows become media cards, notes/files/collections become cards.
 */
@Composable
fun CJGraphPresentationUI(
    modifier: Modifier = Modifier,
    data: ObsidianGraphPresentation,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    /** Tags to show on an annotation card (only used when [data] is an Annotation). */
    annotationTags: List<com.moly3.cedarjam.core.domain.model.TagDTO> = emptyList(),
) {
    val theme = LocalAppTheme.current
    when (data) {
        is ObsidianGraphPresentation.Tag -> CJConnectionItem(
            kind = CJConnectionKind.Tag,
            label = data.value.name,
            modifier = modifier,
            accentColor = data.value.color,
            onClick = onClick,
            trailing = {
                Image(
                    painter = rememberVectorPainter(CloseSM),
                    contentDescription = "remove",
                    modifier = Modifier.size(12.dp).clickable { onDelete() },
                    colorFilter = ColorFilter.tint(theme.colors.secondaryFont),
                )
            },
        )

        is ObsidianGraphPresentation.CollectionRow -> CJConnectionItem(
            kind = CJConnectionKind.Row,
            label = data.value.name,
            modifier = modifier,
            sublabel = data.value.translation,
            mediaRelativePath = data.value.imgRelativePath,
            onClick = onClick,
            trailing = { DeleteIcon(onDelete) },
        )

        is ObsidianGraphPresentation.File -> CJConnectionItem(
            kind = if (data.value.getExtension().equals("md", ignoreCase = true))
                CJConnectionKind.Note else CJConnectionKind.File,
            label = data.value.getShortName(),
            modifier = modifier,
            sublabel = data.value.getRelativePath(),
            onClick = onClick,
            trailing = { DeleteIcon(onDelete) },
        )

        is ObsidianGraphPresentation.Collection -> CJConnectionItem(
            kind = CJConnectionKind.Collection,
            label = data.value.name,
            modifier = modifier,
            onClick = onClick,
            trailing = { DeleteIcon(onDelete) },
        )

        is ObsidianGraphPresentation.Annotation -> CJAnnotationCard(
            pdfRelativePath = data.value.dataPath,
            page = data.value.dataPoint.toInt(),
            x = data.value.x,
            y = data.value.y,
            width = data.value.width,
            height = data.value.height,
            description = data.value.description,
            modifier = modifier,
            tags = annotationTags,
            onClick = onClick,
            trailing = { DeleteIcon(onDelete) },
        )

        is ObsidianGraphPresentation.Unknown -> CJConnectionItem(
            kind = CJConnectionKind.Unresolved,
            label = "?",
            modifier = modifier,
            resolved = false,
            onClick = onClick,
            trailing = { DeleteIcon(onDelete) },
        )
    }
}

@Composable
private fun DeleteIcon(onDelete: () -> Unit) {
    val theme = LocalAppTheme.current
    Image(
        painter = rememberVectorPainter(TrashEmpty),
        contentDescription = "delete",
        modifier = Modifier.size(16.dp).clickable { onDelete() },
        colorFilter = ColorFilter.tint(theme.colors.secondaryFont),
    )
}
