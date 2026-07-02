package com.moly3.cedarjam.pages.page_file.ui.internal

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.moly3.cedarjam.core.domain.model.getValueOrNull
import com.moly3.cedarjam.core.domain.repository.IFilesRepository
import com.moly3.cedarjam.core.domain.service.IUtilsService
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.ui.func.wstatusBarsPaddingCJ
import com.moly3.cedarjam.core.ui.service.IJvmBrowserService
import com.moly3.cedarjam.core.ui.service.MacTrackpadGestureService
import com.moly3.cedarjam.features.feature_file.FileEdit
import com.moly3.cedarjam.features.feature_file_view.FileView
import com.moly3.cedarjam.pages.page_file.Intent
import com.moly3.cedarjam.pages.page_file.State
import kotlinx.coroutines.FlowPreview

/**
 * The file page is now just the document surface. The connections panel
 * (Backlinks / Outgoing / Unlinked / Graph) is reached through the single
 * bottom-right graph FAB → dialog ([NoteMetaConnectionsDock] inside
 * `DialogGraphUIContent`), so there is no longer a duplicate inline dock here.
 */
@OptIn(FlowPreview::class)
@Composable
internal fun PageContent(
    macTrackpadGestureService: MacTrackpadGestureService,
    workspaceSession: WorkspaceSession,
    filesRepository: IFilesRepository,
    utilsService: IUtilsService,
    jvmBrowserService: IJvmBrowserService,
    state: State,
    onIntent: (Intent) -> Unit
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (state.fileType != null) {
            val density = LocalDensity.current.density

            FileView(
                macTrackpadGestureService = macTrackpadGestureService,
                jvmBrowserService = jvmBrowserService,
                utilsService = utilsService,
                filesRepository = filesRepository,
                workspaceSession = workspaceSession,
                modifier = Modifier,
                fileNode = state.fileType,
                compressImage = {
                    onIntent(Intent.CompressImage(it))
                },
                contentFileEdit = { fileType ->
                    val text = remember {
                        try {
                            filesRepository.getNodeText(fileType.fileNode).getValueOrNull() ?: ""
                        } catch (exc: Exception) {
                            ""
                        }
                    }
                    FileEdit(
                        modifier = Modifier.fillMaxSize().wstatusBarsPaddingCJ(),
                        text = text,
                        isCompact = false,
                        onWikiLinkClick = {
                            onIntent(Intent.OpenWikiLink(it))
                        },
                        wikiLinkSuggestions = state.wikiLinkSuggestions,
                        embeds = state.embeds,
                        queries = state.queryResults,
                        onMakeCard = { word, sentence ->
                            onIntent(Intent.MakeCardFromSelection(word, sentence))
                        },
                        onSave = {
                            onIntent(Intent.ChangeTextNode(fileType, it))
                        }
                    )
                },
                contentCanvas = { fileType -> },
                backPage = {
                    onIntent(Intent.PageBack(it))
                },
                nextPage = {
                    onIntent(Intent.PageNext(it))
                },
                toPage = { pdf, page ->
                    onIntent(Intent.ToPage(pdf, page))
                },
                onAddAnnotation = {
                    onIntent(Intent.AddAnnotation(density, it))
                },
                onDeleteAnnotation = {
                    onIntent(Intent.DeleteAnnotation(it))
                },
                annotations = state.annotations
            )
        }
    }
}
