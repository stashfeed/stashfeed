package gomeng.dev.stashplayer.core.network

import com.apollographql.apollo.api.Optional
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.graphql.CreateFavoritesGroupMutation
import gomeng.dev.stashplayer.graphql.FavoritesGroupQuery
import gomeng.dev.stashplayer.graphql.SetFavoritesMutation
import gomeng.dev.stashplayer.graphql.type.BulkSceneUpdateInput
import gomeng.dev.stashplayer.graphql.type.BulkUpdateIdMode
import gomeng.dev.stashplayer.graphql.type.BulkUpdateIds
import gomeng.dev.stashplayer.graphql.type.CriterionModifier
import gomeng.dev.stashplayer.graphql.type.GroupCreateInput
import gomeng.dev.stashplayer.graphql.type.GroupFilterType
import gomeng.dev.stashplayer.graphql.type.StringCriterionInput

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
        val filter = GroupFilterType(name = Optional.present(StringCriterionInput(value = GROUP_NAME, modifier = CriterionModifier.EQUALS)))
        val found = client.run(FavoritesGroupQuery(f = Optional.present(filter))).findGroups.groups
            .firstOrNull { it.name.equals(GROUP_NAME, ignoreCase = true) }
            ?.id
        val id = found ?: if (create) {
            client.run(CreateFavoritesGroupMutation(GroupCreateInput(name = GROUP_NAME))).groupCreate?.id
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
        val input = BulkSceneUpdateInput(
            ids = Optional.present(sceneIds),
            group_ids = Optional.present(
                BulkUpdateIds(ids = Optional.present(listOf(group)), mode = if (favorite) BulkUpdateIdMode.ADD else BulkUpdateIdMode.REMOVE),
            ),
        )
        client.run(SetFavoritesMutation(input))
    }

    /** Every video in the favorites group (empty when the group doesn't exist yet). */
    suspend fun scenes(client: StashGraphQlClient, serverKey: String): List<SceneCardModel> {
        val group = groupId(client, serverKey, create = false) ?: return emptyList()
        return client.findSceneCardsByFilter(mapOf("groups" to mapOf("value" to listOf(group), "modifier" to "INCLUDES")))
    }
}
