package com.moly3.cedarjam.features.feature_file_view

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import com.github.panpf.zoomimage.CoilZoomAsyncImage
import com.github.panpf.zoomimage.compose.rememberZoomState
import com.github.panpf.zoomimage.rememberCoilZoomState
import com.moly3.cedarjam.core.domain.model.AnnotationDTO
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.FileType
import com.moly3.cedarjam.core.domain.model.request.CreateAnnotationRequest
import com.moly3.cedarjam.core.domain.repository.IFilesRepository
import com.moly3.cedarjam.core.domain.service.IUtilsService
import com.moly3.cedarjam.core.domain.service.WorkspaceSession
import com.moly3.cedarjam.core.ui.compositions.LocalImageLoader
import com.moly3.cedarjam.core.ui.func.wstatusBarsPaddingCJ
import com.moly3.cedarjam.core.ui.service.IJvmBrowserService
import com.moly3.cedarjam.core.ui.service.MacTrackpadGestureService
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.unknown
import org.jetbrains.compose.resources.stringResource
import com.moly3.cedarjam.core.ui.uikit.CJZoomableViewLayout
import com.moly3.cedarjam.core.ui.uikit.NeumorphicShape
import com.moly3.cedarjam.features.feature_file_view.internal.MidiUI
import com.moly3.cedarjam.features.feature_file_view.internal.PdfUI
import com.moly3.cedarjam.features.feature_file_view.internal.VideoUI
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.FlowPreview
import vector.DotsHorizontal

@OptIn(FlowPreview::class)
@Composable
fun FileView(
    macTrackpadGestureService: MacTrackpadGestureService,
    filesRepository: IFilesRepository,
    utilsService: IUtilsService,
    jvmBrowserService: IJvmBrowserService,
    workspaceSession: WorkspaceSession,
    modifier: Modifier,
    fileNode: FileType,
    annotations: ImmutableList<AnnotationDTO>,
    onAddAnnotation: (CreateAnnotationRequest) -> Unit,
    onDeleteAnnotation: (AnnotationDTO) -> Unit,
    contentCanvas: @Composable (FileType.Canvas) -> Unit,
    contentFileEdit: @Composable (FileType.Text) -> Unit,
    nextPage: (FileType.PDF) -> Unit = {},
    backPage: (FileType.PDF) -> Unit = {},
    toPage: (FileType.PDF, Int) -> Unit = { pdf, page -> },
    compressImage: (FileTreeNode.File) -> Unit
) {

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (val fl = fileNode) {
            is FileType.Canvas -> contentCanvas(fl)

            is FileType.Video -> VideoUI(
                workspaceSession = workspaceSession,
                fl = fl
            )

            is FileType.MIDI -> MidiUI(
                jvmBrowserService = jvmBrowserService,
                fl = fl,
                filesRepository = filesRepository,
                utilsService = utilsService
            )

            is FileType.PDF -> {

                PdfUI(
                    fileType = fl,
                    macTrackpadGestureService = macTrackpadGestureService,
                    back = { backPage(fl) },
                    forward = { nextPage(fl) },
                    toPage = { toPage(fl, it) },
                    onDeleteAnnotation = onDeleteAnnotation,
                    onAddAnnotation = onAddAnnotation,
                    annotations = annotations,
                )
            }

            is FileType.Image -> {
                val zoomState = rememberCoilZoomState()
                CoilZoomAsyncImage(
                    zoomState = zoomState,
                    model = fl.fileNode.getFullPath(),
                    contentDescription = "view image",
                    modifier = Modifier.fillMaxSize(),
                )
                NeumorphicShape(
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .wstatusBarsPaddingCJ()
                        .align(Alignment.TopEnd).size(40.dp),
                    painter = rememberVectorPainter(DotsHorizontal),
                ) {
                    compressImage(fl.fileNode)
                }
            }

            is FileType.Text -> contentFileEdit(fl)

            FileType.Unknown -> CJText(text = stringResource(Res.string.unknown))
        }
    }
}