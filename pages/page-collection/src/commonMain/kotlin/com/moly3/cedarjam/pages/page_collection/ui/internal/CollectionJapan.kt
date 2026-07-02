package com.moly3.cedarjam.pages.page_collection.ui.internal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.moly3.cedarjam.core.ui.func.rememberPdfThumbnail
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.WorkspacePresentation
import com.moly3.cedarjam.core.ui.components.FlowerCard

@Composable
internal fun CollectionJapan(
    rows: List<CollectionRowDTO>,
    isPdfShow: Boolean,
    isOneWord: Boolean,
    youtubeLink: Boolean,
    webLink: Boolean,
    workspace: WorkspacePresentation?,
    openWebLink: (String) -> Unit = {},
    openRow: (CollectionRowDTO) -> Unit
) {
    FlowRow(
        modifier = Modifier.padding(top = 24.dp).padding(horizontal = 24.dp).fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (row in rows) {
            val isPdf = row.fileRelativePath?.endsWith(".pdf", ignoreCase = true) == true
            val imgBitmap = rememberPdfThumbnail(
                if (isPdfShow && isPdf) row.fileRelativePath else null
            )

            FlowerCard(
                modifier = Modifier,
                text = row.name,
                webLink = if (webLink) row.webLink else null,
                isOneWord = isOneWord,
                documentImage = imgBitmap,
                youtubeLink = if (youtubeLink) getYoutubeThumbnailUrl(row.webLink) else null,
                blurRadius = 3,
                currentProgress = 0,
                progressMax = 0,
                onWebClick = {
                    openWebLink(it)
                },
                onClick = {
                    openRow(row)
                })
        }
    }
}

internal fun getYoutubeThumbnailUrl(videoUrl: String?): String? {
    if (videoUrl.isNullOrEmpty())
        return null
    val regex = Regex(
        "(?:(?:https?://)?(?:www\\.|m\\.)?(?:youtube\\.com|youtu\\.be)/(?:watch\\?v=|embed/|v/)?([\\w-]{11}))"
    )
    val matchResult = regex.find(videoUrl)
    val videoId = matchResult?.groupValues?.get(1)

    return videoId?.let { "https://img.youtube.com/vi/$it/maxresdefault.jpg" }
}