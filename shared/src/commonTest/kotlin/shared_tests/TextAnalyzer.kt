package shared_tests

import com.moly3.cedarjam.core.domain.features.mdprops.WikiLinkSyntax
import kotlin.test.Test
import kotlin.test.assertEquals

class TextAnalyzer {

    @Test
    fun extractLinksTest() {
        val text = """
            2DBRC1NLRLR QS V966C8U 9RBHK6GGOMF0CVLCKEOX6GNYPMJQKWH6DYF IV6RDHOS9LEOH

            [[BOC8H4X019E0I9N]]

            [[WVWVV46BCI8H2C3]]

            [[BRJYQEKTEYT4UQW]]
        """.trimIndent()

        val targets = WikiLinkSyntax.findAll(text).map { it.target }.toList()

        assertEquals(
            listOf("BOC8H4X019E0I9N", "WVWVV46BCI8H2C3", "BRJYQEKTEYT4UQW"),
            targets
        )
    }
}
