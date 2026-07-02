import androidx.compose.ui.graphics.Color
import com.moly3.cedarjam.core.domain.model.CollectionId
import com.moly3.cedarjam.core.domain.model.CollectionRowDTO
import com.moly3.cedarjam.core.domain.model.RowId
import com.moly3.cedarjam.core.domain.model.TagDTO
import com.moly3.cedarjam.core.domain.model.TagId
import com.moly3.cedarjam.core.domain.service.LinkResolver
import com.moly3.cedarjam.core.domain.service.ResolvedLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LinkResolverTest {

    private val resolver = LinkResolver()

    private fun row(id: Long, name: String) = CollectionRowDTO(
        id = RowId(id),
        name = name,
        collectionId = CollectionId(1),
        createdTime = 0,
        modifiedTime = 0,
        points = 0,
    )

    private fun tag(id: Long, name: String) = TagDTO(
        id = TagId(id),
        name = name,
        color = Color(0xFF112233),
        createdTime = 0,
        modifiedTime = 0,
    )

    private fun ws(
        files: List<String> = emptyList(),
        rows: List<CollectionRowDTO> = emptyList(),
        tags: List<TagDTO> = emptyList(),
        aliases: Map<String, List<String>> = emptyMap(),
    ) = LinkResolver.Workspace(files, rows, tags, aliases)

    @Test
    fun resolvesByAlias() {
        val r = resolver.resolve(
            target = "NYC",
            workspace = ws(
                files = listOf("New York City.md"),
                aliases = mapOf("New York City.md" to listOf("NYC", "Big Apple")),
            ),
        )
        assertEquals(ResolvedLink.File("New York City.md"), r)
    }

    @Test
    fun exactTitleWinsOverAlias() {
        // "Note" matches a real title directly, so the alias on another file must not steal it.
        val r = resolver.resolve(
            target = "Note",
            workspace = ws(
                files = listOf("Note.md", "Other.md"),
                aliases = mapOf("Other.md" to listOf("Note")),
            ),
        )
        assertEquals(ResolvedLink.File("Note.md"), r)
    }

    @Test
    fun unknownAliasIsUnresolved() {
        val r = resolver.resolve("Nope", ws(files = listOf("A.md"), aliases = mapOf("A.md" to listOf("Aye"))))
        assertIs<ResolvedLink.Unresolved>(r)
    }

    @Test
    fun resolvesExactRelativePath() {
        val r = resolver.resolve("folder/Note", ws(files = listOf("folder/Note.md")))
        assertEquals(ResolvedLink.File("folder/Note.md"), r)
    }

    @Test
    fun resolvesWithMdFallback() {
        val r = resolver.resolve("Note", ws(files = listOf("Note.md")))
        assertEquals(ResolvedLink.File("Note.md"), r)
    }

    @Test
    fun prefersSourceFolderRelativePathOverTitleElsewhere() {
        val r = resolver.resolve(
            target = "Sibling",
            workspace = ws(files = listOf("a/b/Sibling.md", "x/Sibling.md")),
            sourceRelativePath = "a/b/Current.md",
        )
        assertEquals(ResolvedLink.File("a/b/Sibling.md"), r)
    }

    @Test
    fun resolvesSubfolderPathWithSpacesAndExplicitMd() {
        // Regression: `[[japanese files/Da hoe.md]]` (sub-folder with a space + explicit .md).
        val r = resolver.resolve(
            target = "japanese files/Da hoe.md",
            workspace = ws(files = listOf("japanese files/Da hoe.md", "Other.md")),
        )
        assertEquals(ResolvedLink.File("japanese files/Da hoe.md"), r)
    }

    @Test
    fun resolvesByTitleWhenPathDoesNotMatch() {
        val r = resolver.resolve("My Note", ws(files = listOf("dir/My Note.md")))
        assertEquals(ResolvedLink.File("dir/My Note.md"), r)
    }

    @Test
    fun ambiguousTitleReturnsAllCandidates() {
        val r = resolver.resolve("Dup", ws(files = listOf("a/Dup.md", "b/Dup.md")))
        val ambiguous = assertIs<ResolvedLink.Ambiguous>(r)
        assertEquals(2, ambiguous.candidates.size)
    }

    @Test
    fun resolvesRowByName() {
        val r = resolver.resolve("apple", ws(rows = listOf(row(7, "apple"))))
        assertEquals(ResolvedLink.Row(RowId(7)), r)
    }

    @Test
    fun resolvesTagByName() {
        val r = resolver.resolve("grammar", ws(tags = listOf(tag(3, "grammar"))))
        assertEquals(ResolvedLink.Tag(TagId(3)), r)
    }

    @Test
    fun fileWinsOverRowOfSameName() {
        val r = resolver.resolve(
            "Apple",
            ws(files = listOf("Apple.md"), rows = listOf(row(9, "Apple"))),
        )
        assertEquals(ResolvedLink.File("Apple.md"), r)
    }

    @Test
    fun unknownTargetIsUnresolved() {
        val r = resolver.resolve("nothing here", ws(files = listOf("Note.md")))
        assertEquals(ResolvedLink.Unresolved("nothing here"), r)
    }

    @Test
    fun sameDocumentAnchorResolvesToSource() {
        val r = resolver.resolve(
            target = "#Section",
            workspace = ws(),
            sourceRelativePath = "a/Current.md",
        )
        assertEquals(ResolvedLink.File("a/Current.md", heading = "Section"), r)
    }

    @Test
    fun graphIdMatchesFileNodeScheme() {
        assertEquals("filenode: Note.md", ResolvedLink.File("Note.md").graphId)
    }

    @Test
    fun tagPrefixResolvesTagOnly() {
        val r = resolver.resolve(
            "tag:grammar",
            ws(files = listOf("grammar.md"), tags = listOf(tag(3, "grammar"))),
        )
        assertEquals(ResolvedLink.Tag(TagId(3)), r) // not the same-named file
    }

    @Test
    fun rowPrefixResolvesRowOnly() {
        val r = resolver.resolve(
            "row:apple",
            ws(files = listOf("apple.md"), rows = listOf(row(7, "apple"))),
        )
        assertEquals(ResolvedLink.Row(RowId(7)), r)
    }

    @Test
    fun tagPrefixUnresolvedWhenNoTag() {
        val r = resolver.resolve("tag:missing", ws(tags = listOf(tag(1, "grammar"))))
        assertEquals(ResolvedLink.Unresolved("missing"), r)
    }
}
