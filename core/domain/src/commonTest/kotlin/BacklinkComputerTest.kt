import androidx.compose.ui.graphics.Color
import com.moly3.cedarjam.core.domain.model.AnnotationDTO
import com.moly3.cedarjam.core.domain.model.AnnotationId
import com.moly3.cedarjam.core.domain.model.CollectionId
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.service.BacklinkComputer
import com.moly3.cedarjam.core.domain.service.BacklinkRef
import com.moly3.cedarjam.core.domain.service.LinkResolver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BacklinkComputerTest {

    private fun source(path: String, text: String) =
        BacklinkComputer.FileSource(path, text, path.substringAfterLast('/').substringBeforeLast('.'))

    private fun row(id: Long, name: String, file: String?) = CollectionRowDTO(
        id = RowId(id),
        name = name,
        collectionId = CollectionId(1),
        fileRelativePath = file,
        createdTime = 0,
        modifiedTime = 0,
        points = 0,
    )

    private fun ws(files: List<String>, rows: List<CollectionRowDTO> = emptyList()) =
        LinkResolver.Workspace(files, rows, emptyList<TagDTO>())

    @Test
    fun findsFileThatLinksHere() {
        val sources = listOf(
            source("A.md", "see [[Target]] now"),
            source("B.md", "nothing here"),
            source("Target.md", "i am the target"),
        )
        val refs = BacklinkComputer.fileBacklinks(
            targetRelativePath = "Target.md",
            sources = sources,
            rows = emptyList(),
            resolverWorkspace = ws(sources.map { it.relativePath }),
        )
        assertEquals(listOf(BacklinkRef.File("A.md", "A", context = "see [[Target]] now")), refs)
    }

    @Test
    fun resolvesAliasAndAnchorLinks() {
        val sources = listOf(source("A.md", "[[Target#Heading|shown]] and [[Other]]"))
        val refs = BacklinkComputer.fileBacklinks(
            "Target.md", sources, emptyList(), ws(listOf("A.md", "Target.md", "Other.md")),
        )
        assertEquals(1, refs.size)
        assertTrue(refs.first() is BacklinkRef.File)
    }

    @Test
    fun ignoresSelfLinks() {
        val sources = listOf(source("Target.md", "i link to [[Target]] myself"))
        val refs = BacklinkComputer.fileBacklinks(
            "Target.md", sources, emptyList(), ws(listOf("Target.md")),
        )
        assertTrue(refs.isEmpty())
    }

    @Test
    fun includesRowsAttachedToFile() {
        val rows = listOf(row(5, "Chapter 1", "Target.md"), row(6, "Unrelated", "Other.md"))
        val refs = BacklinkComputer.fileBacklinks(
            "Target.md", emptyList(), rows, ws(listOf("Target.md", "Other.md"), rows),
        )
        assertEquals(listOf(BacklinkRef.Row(RowId(5), CollectionId(1), "Chapter 1")), refs)
    }

    @Test
    fun emptyWhenNothingLinks() {
        val sources = listOf(source("A.md", "no links"), source("B.md", "[[Somewhere Else]]"))
        val refs = BacklinkComputer.fileBacklinks(
            "Target.md", sources, emptyList(), ws(listOf("A.md", "B.md", "Target.md")),
        )
        assertTrue(refs.isEmpty())
    }

    private fun annotation(id: Long, dataPath: String, page: Int) = AnnotationDTO(
        id = AnnotationId(id),
        dataPath = dataPath,
        dataPoint = page.toDouble(),
        description = "highlight",
        x = 0.1f, y = 0.2f, width = 0.3f, height = 0.05f,
        modifiedTime = 0,
        rowId = null,
    )

    @Test
    fun includesAnnotationsOnThisFile() {
        val anns = listOf(annotation(1, "Book.pdf", 3), annotation(2, "Other.pdf", 1))
        val refs = BacklinkComputer.fileBacklinks(
            targetRelativePath = "Book.pdf",
            sources = emptyList(),
            rows = emptyList(),
            resolverWorkspace = ws(listOf("Book.pdf", "Other.pdf")),
            annotations = anns,
        )
        assertEquals(1, refs.size)
        val ref = refs.first()
        assertTrue(ref is BacklinkRef.Annotation && ref.page == 3 && ref.dataPath == "Book.pdf")
    }

    @Test
    fun includesRowsLinkingToFile() {
        val rows = listOf(
            row(5, "Chapter 1", null).copy(exampleSentence = "this is a [[Target]] reference"),
            row(6, "Unrelated", "Other.md")
        )
        val sources = listOf(
            source("Target.md", "i am the target"),
        )
        val refs = BacklinkComputer.fileBacklinks(
            "Target.md", sources, rows, ws(listOf("Target.md"), rows),
        )
        assertEquals(listOf(BacklinkRef.Row(RowId(5), CollectionId(1), "Chapter 1")), refs)
    }
}
