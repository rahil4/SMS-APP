package com.example.smsapp

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/** The tabs above the list. */
internal sealed interface InboxTab {
    /** The first one, with everything that is not archived, or only with what is in no group. */
    data object Main : InboxTab

    data class Group(val name: String) : InboxTab

    data object Archive : InboxTab

    companion object {
        // No group can have these names, because spaces around a name are cut off.
        private const val MAIN_ID = " main"
        private const val ARCHIVE_ID = " archive"

        /** What a tab is stored as. */
        fun id(tab: InboxTab): String = when (tab) {
            Main -> MAIN_ID
            is Group -> tab.name
            Archive -> ARCHIVE_ID
        }

        val Saver: Saver<InboxTab, String> = Saver(
            save = { tab -> id(tab) },
            restore = { id ->
                when (id) {
                    MAIN_ID -> Main
                    ARCHIVE_ID -> Archive
                    else -> Group(id)
                }
            },
        )
    }
}

/** How the list is sorted into tabs. A conversation is in one group at most. */
internal data class ConversationGroups(
    /** In the order of their tabs. */
    val names: List<String>,
    /** The group of each conversation, by [Conversation.key]. */
    val groupOf: Map<String, String>,
    /** Their messages come without a notification. */
    val mutedNames: Set<String>,
    /** Whether the first tab leaves out the conversations of the groups. */
    val isMainWithoutGroups: Boolean,
    /** The colour of the top bar of each group, as an ARGB number. A group without one has the usual blue. */
    val colors: Map<String, Int>,
    /** The tabs that show only conversations with unread messages, by [InboxTab.id]. */
    val unreadOnlyTabs: Set<String>,
) {
    fun isUnreadOnly(tab: InboxTab) = InboxTab.id(tab) in unreadOnlyTabs

    /** The tabs that show a conversation. An archived one is only in the archive, and from there it returns to its group. */
    fun tabsOf(conversation: Conversation): Set<InboxTab> {
        if (conversation.isArchived) return setOf(InboxTab.Archive)
        val group = InboxTab.Group(groupOf[conversation.key] ?: return setOf(InboxTab.Main))
        return if (isMainWithoutGroups) setOf(group) else setOf(InboxTab.Main, group)
    }

    /** Tells in a list of all conversations where one of them is, if it is not just in the first tab. */
    fun placeOf(conversation: Conversation): String? = if (conversation.isArchived) "بایگانی" else groupOf[conversation.key]
}

/** The groups, stored on this device only. */
internal object ConversationGroupsRepository {
    private const val PREFERENCES_NAME = "sms_app_preferences"
    private const val GROUPS_KEY = "conversation_group_names"
    private const val ASSIGNMENTS_KEY = "conversation_group_assignments"
    private const val MUTED_GROUPS_KEY = "muted_conversation_groups"
    private const val MAIN_WITHOUT_GROUPS_KEY = "main_tab_without_groups"
    private const val GROUP_COLORS_KEY = "conversation_group_colors"
    private const val UNREAD_ONLY_TABS_KEY = "unread_only_tabs"

    /** The names of the other tabs. */
    private val reservedNames = setOf("همه", "اصلی", "بایگانی")

    /** Compose does not notice that a preference has changed. A screen that shows the groups reads them again when this has. */
    var changes by mutableIntStateOf(0)
        private set

    fun load(context: Context): ConversationGroups {
        val preferences = preferences(context)
        val names = names(context)
        val stored = runCatching { JSONObject(preferences.getString(ASSIGNMENTS_KEY, null) ?: "{}") }.getOrDefault(JSONObject())
        return ConversationGroups(
            names = names,
            // Up to version 0.1.52 these were addresses, so one number can be here in several ways to write it.
            groupOf = stored.keys().asSequence()
                .associate { address -> conversationKey(address) to stored.optString(address).trim() }
                .filterValues { it in names },
            mutedNames = preferences.getStringSet(MUTED_GROUPS_KEY, null).orEmpty().toSet(),
            isMainWithoutGroups = names.isNotEmpty() && preferences.getBoolean(MAIN_WITHOUT_GROUPS_KEY, false),
            colors = runCatching { JSONObject(preferences.getString(GROUP_COLORS_KEY, null) ?: "{}") }.getOrDefault(JSONObject())
                .let { stored ->
                    stored.keys().asSequence()
                        .associateWith { key -> stored.optInt(key) }
                        .filterKeys { it in names }
                        .filterValues { it != 0 }
                },
            unreadOnlyTabs = preferences.getStringSet(UNREAD_ONLY_TABS_KEY, null).orEmpty()
                .filter { it == InboxTab.id(InboxTab.Main) || it == InboxTab.id(InboxTab.Archive) || it in names }
                .toSet(),
        )
    }

    private fun names(context: Context): List<String> {
        val stored = runCatching { JSONArray(preferences(context).getString(GROUPS_KEY, null) ?: "[]") }.getOrDefault(JSONArray())
        return List(stored.length()) { stored.optString(it).trim() }.filter(String::isNotEmpty).distinct()
    }

    fun isMuted(context: Context, address: String): Boolean {
        val groups = load(context)
        return groups.groupOf[conversationKey(address)] in groups.mutedNames
    }

    /** Fails if the name is empty or belongs to another tab. */
    fun createGroup(context: Context, rawName: String): Boolean {
        val name = rawName.trim()
        val names = names(context)
        if (!isFree(name, names)) return false
        change(context) { putNames(names + name) }
        return true
    }

    /** Without a [groupName] the conversations are in no group then. */
    fun assignGroup(context: Context, addresses: Set<String>, groupName: String?) {
        val keys = addresses.mapTo(mutableSetOf(), ::conversationKey)
        val others = load(context).groupOf - keys
        change(context) { putAssignments(if (groupName == null) others else others + keys.associateWith { groupName }) }
    }

    /** The group keeps its conversations, its place and its settings. Fails if the name is empty or belongs to another tab. */
    fun renameGroup(context: Context, oldName: String, rawNewName: String): Boolean {
        val newName = rawNewName.trim()
        val groups = load(context)
        if (!isFree(newName, groups.names - oldName)) return false
        fun renamed(name: String) = if (name == oldName) newName else name
        change(context) {
            putNames(groups.names.map(::renamed))
            putAssignments(groups.groupOf.mapValues { renamed(it.value) })
            putStringSet(MUTED_GROUPS_KEY, groups.mutedNames.mapTo(mutableSetOf(), ::renamed))
            putString(GROUP_COLORS_KEY, JSONObject(groups.colors.mapKeys { (name, _) -> renamed(name) }).toString())
            putStringSet(UNREAD_ONLY_TABS_KEY, groups.unreadOnlyTabs.mapTo(mutableSetOf()) { if (it == oldName) newName else it })
        }
        return true
    }

    /** Its conversations are in no group then. */
    fun deleteGroup(context: Context, name: String) {
        val groups = load(context)
        change(context) {
            putNames(groups.names - name)
            putAssignments(groups.groupOf.filterValues { it != name })
            putStringSet(MUTED_GROUPS_KEY, groups.mutedNames - name)
            putString(GROUP_COLORS_KEY, JSONObject(groups.colors - name).toString())
            putStringSet(UNREAD_ONLY_TABS_KEY, groups.unreadOnlyTabs - name)
        }
    }

    /** Moves the tab of a group by one place, towards the first tab or away from it. */
    fun moveGroup(context: Context, name: String, towardsFirst: Boolean) {
        val names = names(context).toMutableList()
        val from = names.indexOf(name)
        val to = if (towardsFirst) from - 1 else from + 1
        if (from < 0 || to !in names.indices) return
        names.add(to, names.removeAt(from))
        change(context) { putNames(names) }
    }

    fun setMuted(context: Context, name: String, muted: Boolean) {
        val mutedNames = load(context).mutedNames
        change(context) { putStringSet(MUTED_GROUPS_KEY, if (muted) mutedNames + name else mutedNames - name) }
    }

    fun setMainWithoutGroups(context: Context, withoutGroups: Boolean) =
        change(context) { putBoolean(MAIN_WITHOUT_GROUPS_KEY, withoutGroups) }

    /** The colour of a group's top bar. With [argb] as null the usual blue is back. */
    fun setGroupColor(context: Context, name: String, argb: Int?) {
        val colors = load(context).colors.toMutableMap()
        if (argb == null) colors.remove(name) else colors[name] = argb
        change(context) { putString(GROUP_COLORS_KEY, JSONObject(colors).toString()) }
    }

    /** Whether the tab of [tabId] shows only conversations with unread messages. */
    fun setUnreadOnly(context: Context, tabId: String, unreadOnly: Boolean) {
        val tabs = load(context).unreadOnlyTabs
        change(context) { putStringSet(UNREAD_ONLY_TABS_KEY, if (unreadOnly) tabs + tabId else tabs - tabId) }
    }

    private fun isFree(name: String, others: List<String>): Boolean =
        name.isNotEmpty() && name !in reservedNames && others.none { it.equals(name, ignoreCase = true) }

    private fun SharedPreferences.Editor.putNames(names: List<String>) = putString(GROUPS_KEY, JSONArray(names).toString())

    private fun SharedPreferences.Editor.putAssignments(groupOf: Map<String, String>) =
        putString(ASSIGNMENTS_KEY, JSONObject(groupOf).toString())

    private fun change(context: Context, change: SharedPreferences.Editor.() -> Unit) {
        preferences(context).edit().apply(change).apply()
        changes++
    }

    internal fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
}

/** Where the list of each tab was scrolled to, so it is still there the next time the tab is shown, also after the app is closed. */
internal object TabListPositions {
    private const val KEY = "tab_list_positions"

    fun load(context: Context, id: String): Pair<Int, Int> {
        val stored = runCatching { JSONObject(ConversationGroupsRepository.preferences(context).getString(KEY, null) ?: "{}") }
            .getOrDefault(JSONObject())
        val entry = stored.optJSONObject(id) ?: return 0 to 0
        return entry.optInt("index", 0).coerceAtLeast(0) to entry.optInt("offset", 0).coerceAtLeast(0)
    }

    fun save(context: Context, id: String, index: Int, offset: Int) {
        if (index < 0) return
        val preferences = ConversationGroupsRepository.preferences(context)
        val stored = runCatching { JSONObject(preferences.getString(KEY, null) ?: "{}") }.getOrDefault(JSONObject())
        stored.put(id, JSONObject().put("index", index).put("offset", offset))
        preferences.edit().putString(KEY, stored.toString()).apply()
    }
}
