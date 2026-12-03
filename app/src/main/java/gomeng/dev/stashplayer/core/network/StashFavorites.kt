package gomeng.dev.stashplayer.core.network

import gomeng.dev.stashplayer.core.model.SceneCardModel

/**
 * Favorite videos live in a Stash group named [GROUP_NAME], so they show on every device and in the Stash web UI.
 * The app keeps a local copy (Room) for instant display; [gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository]
 * syncs both ways.
 */
object StashFavorites {
    const val GROUP_NAME = "Favorites"
    private val groupIds = mutableMapOf<String, String>()

    /** The favorites group's ID on this server; created on first use when [create] is set. */
    suspend fun groupId(client: StashGraphQlClient, serverKey: String, create: Boolean): String? {
        groupIds[serverKey]?.let { return it }
        val find = """
            query FavoritesGroup(${'$'}f: GroupFilterType) { findGroups(group_filter: ${'$'}f) { groups { id name } } }
        """
        val groups = graphQlData(
            client.executeRaw(find, mapOf("f" to mapOf("name" to mapOf("value" to GROUP_NAME, "modifier" to "EQUALS")))),
        ).optJSONObject("findGroups")?.optJSONArray("groups")
        val found = (0 until (groups?.length() ?: 0)).mapNotNull { groups?.optJSONObject(it) }
            .firstOrNull { it.optString("name").equals(GROUP_NAME, ignoreCase = true) }
            ?.optNullableString("id")
        val id = found ?: if (create) {
            val mutation = """
                mutation CreateFavoritesGroup(${'$'}input: GroupCreateInput!) { groupCreate(input: ${'$'}input) { id } }
            """
            graphQlData(client.executeRaw(mutation, mapOf("input" to mapOf("name" to GROUP_NAME))))
                .optJSONObject("groupCreate")?.optNullableString("id")
        } else {
            null
        }
        id?.let { groupIds[serverKey] = it }
        return id
    }

    /** Adds or removes videos from the favorites group. */
    suspend fun set(client: StashGraphQlClient, serverKey: String, sceneIds: List<String>, favorite: Boolean) {
        if (sceneIds.isEmpty()) return
        val group = groupId(client, serverKey, create = favorite) ?: return
        val mutation = """
            mutation SetFavorites(${'$'}input: BulkSceneUpdateInput!) { bulkSceneUpdate(input: ${'$'}input) { id } }
        """
        val input = mapOf(
            "ids" to sceneIds,
            "group_ids" to mapOf("ids" to listOf(group), "mode" to if (favorite) "ADD" else "REMOVE"),
        )
        graphQlData(client.executeRaw(mutation, mapOf("input" to input)))
    }

    /** Every video in the favorites group (empty when the group doesn't exist yet). */
    suspend fun scenes(client: StashGraphQlClient, serverKey: String): List<SceneCardModel> {
        val group = groupId(client, serverKey, create = false) ?: return emptyList()
        return client.findSceneCardsByFilter(mapOf("groups" to mapOf("value" to listOf(group), "modifier" to "INCLUDES")))
    }
}
