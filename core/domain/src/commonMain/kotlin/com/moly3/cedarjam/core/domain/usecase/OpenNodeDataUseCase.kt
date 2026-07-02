package com.moly3.cedarjam.core.domain.usecase

import com.moly3.cedarjam.core.domain.model.bind
import com.moly3.cedarjam.core.domain.model.navigation.input.CollectionPageInput
import com.moly3.cedarjam.core.domain.model.navigation.input.CollectionRowPageInput
import com.moly3.cedarjam.core.domain.model.navigation.input.FilePageInput
import com.moly3.cedarjam.core.domain.model.navigation.input.TagPageInput
import com.moly3.cedarjam.core.domain.model.NavigateToFile
import com.moly3.cedarjam.core.domain.model.NavigateToFile.*
import com.moly3.cedarjam.core.domain.model.ResultWrapper
import com.moly3.cedarjam.core.domain.model.navigation.input.AnnotationPageInput
import com.moly3.cedarjam.core.domain.model.resultBlock
import com.moly3.cedarjam.core.domain.model.node.ObsidianGraphData
import com.moly3.cedarjam.core.domain.usecase.IOpenNodeDataUseCase.Result.*

class OpenNodeDataUseCase(
    private val navigateToFileUseCase: INavigateToFileUseCase,
) : IOpenNodeDataUseCase {
    override suspend fun invoke(
        data: ObsidianGraphData,
        isFromGraph: Boolean
    ): ResultWrapper<IOpenNodeDataUseCase.Result, String> {
        return resultBlock(onError = { e -> "" }) {
            when (data) {
                is ObsidianGraphData.Collection -> ToCollection(
                    CollectionPageInput(
                        collectionId = data.id
                    )
                )

                is ObsidianGraphData.CollectionRow -> CollRow(
                    CollectionRowPageInput(
                        collectionId = data.collectionId,
                        rowId = data.id
                    )
                )

                is ObsidianGraphData.File -> {
                    val result =
                        navigateToFileUseCase.invoke(
                            RelativePath(
                                data.relativePath
                            )
                        )
                    val timestamp = bind(result = result)
                    IOpenNodeDataUseCase.Result.File(
                        FilePageInput(
                            timestamp = timestamp
                        )
                    )
                }

                is ObsidianGraphData.Tag -> ToTag(
                    TagPageInput(
                        id = data.id,
                        isOpenGraphDialog = isFromGraph
                    )
                )

                is ObsidianGraphData.Annotation -> {
                    val result =
                        navigateToFileUseCase.invoke(
                            RelativePath(
                                data.dataPath
                            )
                        )
                    val timestamp = bind(result = result)
                    IOpenNodeDataUseCase.Result.File(
                        FilePageInput(
                            timestamp = timestamp,
                            type = FilePageInput.FilePageType.Pdf(page = data.dataPoint.toInt())
                        )
                    )
                }

                // A ghost/missing note has nothing to open yet.
                is ObsidianGraphData.Unresolved ->
                    throw IllegalStateException("unresolved link: ${data.target}")
            }
        }
    }
}