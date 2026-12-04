package gomeng.dev.stashplayer.core.network

import com.apollographql.apollo.ast.parseAsGQLDocument
import com.apollographql.apollo.ast.validateAsExecutable
import com.apollographql.apollo.ast.validateAsSchema
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The editor builds its queries per item kind at runtime, so Apollo can't check them at build time like the
 * operations in src/main/graphql/stash. This test checks every variant against the same Stash schema.
 */
class StashItemEditingQueriesTest {
    private val schema = File("src/main/graphql/stash/schema.graphqls").readText()
        .parseAsGQLDocument().getOrThrow().validateAsSchema().getOrThrow()

    private fun assertValid(label: String, query: String) {
        val document = query.parseAsGQLDocument().getOrThrow()
        val issues = document.validateAsExecutable(schema).issues
        assertTrue("$label: ${issues.joinToString { it.message }}", issues.isEmpty())
    }

    @Test
    fun everyKindSpecificQueryMatchesTheSchema() {
        EditableKind.entries.forEach { kind ->
            assertValid("find $kind", findQuery(kind))
            assertValid("scrapers $kind", scrapersQuery(kind))
            assertValid("edit $kind", editMutation(kind))
            assertValid("performers $kind", itemPerformersQuery(kind))
            assertValid("scrape url $kind", scrapeUrlQuery(kind))
            assertValid("scrape single $kind", scrapeSingleQuery(kind))
        }
    }

    @Test
    fun searchAndCreateQueriesMatchTheSchema() {
        assertValid("search performers", editSearchQuery("findPerformers", "performers", "disambiguation"))
        assertValid("search tags", editSearchQuery("findTags", "tags", null))
        assertValid("search studios", editSearchQuery("findStudios", "studios", null))
        assertValid("create performer", editCreateMutation("performerCreate", "PerformerCreateInput"))
        assertValid("create tag", editCreateMutation("tagCreate", "TagCreateInput"))
        assertValid("create studio", editCreateMutation("studioCreate", "StudioCreateInput"))
    }
}
