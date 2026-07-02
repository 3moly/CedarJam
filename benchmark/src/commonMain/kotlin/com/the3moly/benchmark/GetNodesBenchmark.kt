package com.the3moly.benchmark

import com.moly3.cedarjam.core.data.FilesRepository
import com.moly3.cedarjam.core.domain.model.FileName
import com.moly3.cedarjam.core.domain.model.FileTreeNode
import com.moly3.cedarjam.core.domain.model.FileTreeNode.Companion.getAll
import com.moly3.cedarjam.core.domain.model.ResultWrapper
import com.moly3.cedarjam.core.storage.func.createSystemFilesManager
import kotlinx.benchmark.*
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlin.random.Random

@State(Scope.Benchmark)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 3, time = 1)
open class GetNodesBenchmark {

    private lateinit var filesRepo: FilesRepository
    private lateinit var workspacePathStr: String
    private lateinit var workspacePath: Path

    @Param("10", "50", "100")
    var totalFilesCount: Int = 50

    @Setup
    fun setup() {
        filesRepo = FilesRepository(createSystemFilesManager())

        // Resolve a multiplatform temporary directory path
        workspacePathStr = getSystemTempDirectory() + "/cedarjam_bench_workspace"
        workspacePath = Path(workspacePathStr)

        // Ensure clean state before starting
        cleanDirectory(workspacePath)
        SystemFileSystem.createDirectories(workspacePath)

        // 1. Create a nested subdirectory via filesRepo
        val subDirRelativePath = "notes_folder"
        val fullSubDirPath = "$workspacePathStr/$subDirRelativePath"
        filesRepo.createDirectory(
            workspacePath = workspacePathStr,
            fullPath = fullSubDirPath,
            isMustCreate = true
        )

        // 2. Populate Markdown files using domain nodes
        for (i in 1..totalFilesCount) {
            val parentRelative = if (i % 2 == 0) "" else subDirRelativePath

            val markdownFileNode = FileTreeNode.File(
                name = FileName(name = "note_$i", extension = "md"),
                workspaceFullPath = workspacePathStr,
                parentRelativePath = parentRelative,
                createdTime = 0L,
                modifiedTime = 0L
            )

            val result = filesRepo.createNode(
                workspacePath = workspacePathStr,
                node = markdownFileNode,
                byteArray = null
            )

            if (result is ResultWrapper.Success) {
                val mockContent = """
                    # Note $i
                    This is commonMain generated text content for benchmarking.
                    Link connection: [[note_${Random.nextInt(1, totalFilesCount)}]]
                """.trimIndent()

                filesRepo.setNodeText(result.value as FileTreeNode.File, mockContent)
            }
        }
    }

    @TearDown
    fun tearDown() {
        cleanDirectory(workspacePath)
    }

    @Benchmark
    fun getNodes() {
        filesRepo.getNodes(
            workspacePath = workspacePathStr,
            absolutePath = workspacePathStr
        )
    }

    /**
     * Helper to safely remove all files and subdirectories recursively using kotlinx.io
     */
    private fun cleanDirectory(path: Path) {
        if (!SystemFileSystem.exists(path)) return

        // kotlinx.io doesn't offer a direct recursive walk, so your repo's inner structures
        // or simple platform fallback handles it. For safety in a benchmark setup:
        try {
            // If getNodes is working, we can use it to get all paths to delete
            val nodes = filesRepo.getNodes(workspacePathStr, workspacePathStr)
                .getAll(isSkipOwnNode = false)

            // Delete files first, then directories
            nodes.filterIsInstance<FileTreeNode.File>().forEach { filesRepo.deleteNode(it) }
            nodes.filterIsInstance<FileTreeNode.Directory>().forEach { filesRepo.deleteNode(it) }

            SystemFileSystem.delete(path, mustExist = false)
        } catch (e: Exception) {
            // Fallback clear block if directory is already wiped
        }
    }

    /**
     * Cross-platform temporary directory path collection
     */
    private fun getSystemTempDirectory(): String {
        // Simple, zero-dependency environment fallback for JVM, Native, and JS (Node) targets
        return "build/tmp"
    }
}