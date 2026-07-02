package com.moly3.cedarjam.features.feature_settings.child.sync.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.func.formatFileSize
import com.moly3.cedarjam.core.domain.model.UIState
import com.moly3.cedarjam.core.domain.usecase.GetSyncStatus
import com.moly3.cedarjam.core.domain.usecase.SyncFileItem
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import com.moly3.cedarjam.core.ui.uikit.CJCircularProgressIndicator
import com.moly3.cedarjam.core.ui.uikit.CJDraggableArea
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.core.ui.uikit.CJToolbar
import com.moly3.cedarjam.features.feature_settings.child.SettingsContent
import com.moly3.cedarjam.features.feature_settings.child.sync.ISettingsSyncComponent
import com.moly3.cedarjam.features.feature_settings.child.sync.Intent
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.f_settings_general_title
import com.moly3.cedarjam.ui.preparing
import com.moly3.cedarjam.ui.sync
import com.moly3.cedarjam.ui.to_download
import com.moly3.cedarjam.ui.to_upload
import org.jetbrains.compose.resources.stringResource

// Semantic sync direction colors (not theme accent): dark pink = upload, blue = download.
private val UploadColor = Color(0xFFD81B72)
private val DownloadColor = Color(0xFF2F88FF)

@Composable
fun SettingsSyncUI(component: ISettingsSyncComponent) {
    val state by component.state.collectAsState()
    SettingsContent {
        CJDraggableArea {
            CJToolbar(
                title = stringResource(Res.string.f_settings_general_title),
                onBack = { component.onIntent(Intent.Back) },
                onClose = { component.onIntent(Intent.Close) }
            )
        }

        val channel = state.uploadStateChannel
        val isBusy = channel is UIState.Success && channel.data.progress != channel.data.all

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- Sync button + progress ---
            Box(
                modifier = Modifier.padding(vertical = 20.dp).size(132.dp),
                contentAlignment = Alignment.Center
            ) {
                when (channel) {
                    is UIState.Success -> {
                        val overall = if (channel.data.all > 0)
                            channel.data.progress.toFloat() / channel.data.all.toFloat() else 0f
                        CJCircularProgressIndicator(Modifier.size(132.dp), progress = overall)
                    }

                    UIState.Loading -> CJCircularProgressIndicator(Modifier.size(132.dp))
                    else -> {}
                }

                Box(
                    Modifier
                        .size(112.dp)
                        .clip(RoundedCornerShape(56.dp))
                        .background(LocalAppTheme.current.colors.backgroundSecondary)
                        .border(
                            width = 2.dp,
                            color = LocalAppTheme.current.primaryColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(56.dp)
                        )
                        .let { if (!isBusy) it.clickable { component.onIntent(Intent.Sync) } else it },
                    contentAlignment = Alignment.Center
                ) {
                    CJText(text = stringResource(Res.string.sync), fontWeight = FontWeight.Medium)
                }
            }

            // --- Status line ---
            when (channel) {
                is UIState.Error -> CJText(text = channel.error, color = Color.Red, fontSize = 12.sp)
                UIState.Loading -> CJText(text = stringResource(Res.string.preparing), fontSize = 12.sp)
                is UIState.Success -> CJText(
                    text = "${channel.data.message}  ${channel.data.progress}/${channel.data.all}",
                    fontSize = 12.sp,
                    color = LocalAppTheme.current.colors.secondaryFont
                )
            }

            Spacer(Modifier.size(12.dp))

            // --- File lists (sizes, ↑ upload / ↓ download) ---
            val versions = state.fileVersionsState
            if (versions is UIState.Success) {
                Box(Modifier.weight(1f)) { FileSyncLists(versions.data) }
            }
        }
    }
}

@Composable
private fun FileSyncLists(status: GetSyncStatus) {
    LazyColumn(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (status.toUpload.isEmpty() && status.toDownload.isEmpty()) {
            item {
                CJText(
                    text = "Up to date",
                    fontSize = 12.sp,
                    color = LocalAppTheme.current.colors.secondaryFont,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        if (status.toUpload.isNotEmpty()) {
            item {
                SectionHeader(
                    arrow = "↑",
                    color = UploadColor,
                    title = stringResource(Res.string.to_upload),
                    count = status.toUpload.size,
                    totalBytes = status.uploadBytes
                )
            }
            items(status.toUpload, key = { "up:" + it.relativePath }) { FileRow(it, UploadColor) }
        }

        if (status.toDownload.isNotEmpty()) {
            item {
                SectionHeader(
                    arrow = "↓",
                    color = DownloadColor,
                    title = stringResource(Res.string.to_download),
                    count = status.toDownload.size,
                    totalBytes = status.downloadBytes
                )
            }
            items(status.toDownload, key = { "down:" + it.relativePath }) { FileRow(it, DownloadColor) }
        }
    }
}

@Composable
private fun SectionHeader(arrow: String, color: Color, title: String, count: Int, totalBytes: Long) {
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CJText(text = arrow, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(6.dp))
        CJText(text = "$title ($count)", color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        CJText(text = formatFileSize(totalBytes), color = color, fontSize = 12.sp)
    }
}

@Composable
private fun FileRow(item: SyncFileItem, color: Color) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Spacer(Modifier.width(8.dp))
        CJText(
            text = item.relativePath,
            fontSize = 11.sp,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        CJText(
            text = item.size?.let { formatFileSize(it) } ?: "",
            fontSize = 11.sp,
            color = LocalAppTheme.current.colors.secondaryFont
        )
    }
}
