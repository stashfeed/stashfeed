package gomeng.dev.stashplayer.core.network

import gomeng.dev.stashplayer.feature.search.globalSearch
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The typed path ([StashGraphQlClient.run]) against a fake server: request body out, typed data back. */
class StashTypedGraphQlTest {
    private val sent = mutableListOf<JSONObject>()

    private fun client(vararg responses: String): StashGraphQlClient {
        val queue = ArrayDeque(responses.toList())
        val http = OkHttpClient.Builder().addInterceptor(
            Interceptor { chain ->
                val body = Buffer().also { chain.request().body!!.writeTo(it) }.readUtf8()
                sent += JSONObject(body)
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(queue.removeFirst().toResponseBody("application/json".toMediaType()))
                    .build()
            },
        ).build()
        return StashGraphQlClient(StashServerProfile(baseUrl = "https://stash.example"), http)
    }

    @Test
    fun favoritesGroupIsFoundByNameAndScenesAreAdded() = runBlocking {
        val client = client(
            """{"data":{"findGroups":{"groups":[{"id":"7","name":"favorites"}]}}}""",
            """{"data":{"bulkSceneUpdate":[{"id":"1"},{"id":"2"}]}}""",
        )
        StashFavorites.set(client, "typed-test", listOf("1", "2"), favorite = true)

        assertEquals(2, sent.size)
        val find = sent[0]
        assertTrue(find.getString("query").contains("findGroups"))
        assertEquals("Favorites", find.getJSONObject("variables").getJSONObject("f").getJSONObject("name").getString("value"))
        val update = sent[1].getJSONObject("variables").getJSONObject("input")
        assertEquals(listOf("1", "2"), update.getJSONArray("ids").let { a -> List(a.length()) { a.getString(it) } })
        assertEquals("ADD", update.getJSONObject("group_ids").getString("mode"))
        assertEquals("7", update.getJSONObject("group_ids").getJSONArray("ids").getString(0))
    }

    @Test
    fun globalSearchMapsEveryKind() = runBlocking {
        val client = client(
            """{"data":{
              "findScenes":{"count":31,"scenes":[{"id":"1","title":"","date":null,"studio":{"name":"Studio A"},
                "files":[{"duration":125.0,"basename":"clip.mp4"}],"paths":{"screenshot":"https://stash.example/scene/1/screenshot","preview":null}}]},
              "findGalleries":{"count":1,"galleries":[{"id":"2","title":null,"image_count":12,"folder":{"path":"/data/beach"},"files":[],"paths":{"cover":"https://stash.example/gallery/2/cover"}}]},
              "findImages":{"count":0,"images":[]},
              "findPerformers":{"count":1,"performers":[{"id":"3","name":"Jo","disambiguation":"","image_path":null,"scene_count":4}]},
              "findStudios":{"count":0,"studios":[]},
              "findTags":{"count":1,"tags":[{"id":"4","name":"Outdoor","image_path":null,"scene_count":9}]}
            }}""",
        )
        val result = client.globalSearch("beach", 12)

        val variables = sent.single().getJSONObject("variables")
        assertEquals("beach", variables.getString("q"))
        assertEquals(12, variables.getInt("perKind"))
        val scene = result.scenes.single()
        assertEquals("clip.mp4", scene.title)
        assertEquals("Studio A", scene.studio)
        assertTrue(scene.durationText.isNotBlank())
        assertEquals("beach", result.galleries.single().title)
        assertEquals(null, result.performers.single().subtitle)
        assertEquals(31, result.counts[gomeng.dev.stashplayer.feature.search.SearchKind.Videos])
        assertTrue(!result.isEmpty)
    }

    @Test
    fun graphQlErrorsAreThrown() = runBlocking {
        val client = client("""{"errors":[{"message":"not allowed"}],"data":null}""")
        val error = runCatching { StashFavorites.groupId(client, "typed-test-errors", create = false) }.exceptionOrNull()
        assertEquals("not allowed", error?.message)
    }
}
