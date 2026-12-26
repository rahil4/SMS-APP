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
    /** The first one, with everything that is not archived, or only with what is in no category. */
    data object Main : InboxTab

    /** The people one writes back and forth with. */
    data object Chat : InboxTab

    /** The banks: their notices, transactions and one-time codes. */
    data object Bank : InboxTab

    /** The systems and announcements that only speak: services, sites, operators. */
    data object Systems : InboxTab

    data class Group(val name: String) : InboxTab

    data object Archive : InboxTab

    /** Marked as spam by the user: in no tab of the bar, seen only on the spam screen. */
    data object Spam : InboxTab

    companion object {
        // No group can have these names, because spaces around a name are cut off.
        private const val MAIN_ID = " main"
        private const val CHAT_ID = " chat"
        private const val BANK_ID = " bank"
        private const val SYSTEMS_ID = " systems"
        private const val ARCHIVE_ID = " archive"
        private const val SPAM_ID = " spam"

        /** Stored for a conversation the user kept out of every category, whatever its messages suggest. */
        const val NONE_ID = " none"

        /** The categories that are there without being made, between the main tab and one's own groups. */
        val defaultCategories = listOf(Chat, Bank, Systems)

        val defaultIds = setOf(CHAT_ID, BANK_ID, SYSTEMS_ID)

        /** What a tab is stored as. */
        fun id(tab: InboxTab): String = when (tab) {
            Main -> MAIN_ID
            Chat -> CHAT_ID
            Bank -> BANK_ID
            Systems -> SYSTEMS_ID
            is Group -> tab.name
            Archive -> ARCHIVE_ID
            Spam -> SPAM_ID
        }

        /** The tab a stored id stands for, if any. */
        fun fromId(id: String): InboxTab? = when (id) {
            MAIN_ID -> Main
            CHAT_ID -> Chat
            BANK_ID -> Bank
            SYSTEMS_ID -> Systems
            ARCHIVE_ID -> Archive
            SPAM_ID -> Spam
            else -> null
        }

        /** The tab's name. The bar wears only icons for the default categories, so their names live in the settings. */
        fun label(tab: InboxTab): String = when (tab) {
            Main -> "همه"
            Chat -> "چت"
            Bank -> "بانک"
            Systems -> "سامانه‌ها"
            is Group -> tab.name
            Archive -> "بایگانی"
            Spam -> "اسپم"
        }

        val Saver: Saver<InboxTab, String> = Saver(
            save = { tab -> id(tab) },
            restore = { id ->
                when (id) {
                    MAIN_ID -> Main
                    CHAT_ID -> Chat
                    BANK_ID -> Bank
                    SYSTEMS_ID -> Systems
                    ARCHIVE_ID -> Archive
                    SPAM_ID -> Spam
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
    /** The colour of the top bar of each group, as an ARGB number. A group without one has the usual blue. */
    val colors: Map<String, Int>,
    /** The tabs that show only conversations with unread messages, by [InboxTab.id]. */
    val unreadOnlyTabs: Set<String>,
    /** The picture each group of one's own wears, by the group's name. */
    val icons: Map<String, String> = emptyMap(),
    /** The tabs switched off in the settings. Their conversations are still in the main tab. */
    val hiddenTabs: Set<String> = emptySet(),
    /** The conversations the user marked as spam, by [Conversation.key]. They sit in no tab of the bar. */
    val spamKeys: Set<String> = emptySet(),
) {
    fun isUnreadOnly(tab: InboxTab) = InboxTab.id(tab) in unreadOnlyTabs

    fun isVisible(tab: InboxTab) = InboxTab.id(tab) !in hiddenTabs

    fun isMuted(tab: InboxTab) = InboxTab.id(tab) in mutedNames

    /** Whether the user marked this conversation as spam. */
    fun isSpam(conversation: Conversation): Boolean = conversation.key in spamKeys

    /**
     * The tab a conversation was put in by hand, if it was: one's own group, a default category, or
     * deliberately none. Null when it was never put anywhere, or sits nowhere by the user's word.
     */
    fun assignedTabOf(conversation: Conversation): InboxTab? = when (val assigned = groupOf[conversation.key]) {
        null -> null
        InboxTab.NONE_ID -> null
        else -> InboxTab.fromId(assigned) ?: InboxTab.Group(assigned)
    }

    /** Whether the user has had a say in where this conversation goes. */
    fun hasAssignedTab(conversation: Conversation): Boolean = conversation.key in groupOf

    /**
     * The tabs that show a conversation: exactly one. An archived one is only in the archive, and
     * from there it returns to its place. Nothing is sorted by what a conversation looks like: only
     * the user's own word puts it anywhere, and what was never put anywhere — a new message included —
     * sits in the main tab alone, while what was put somewhere sits only there. The main tab is for
     * the unplaced.
     */
    fun tabsOf(conversation: Conversation): Set<InboxTab> {
        if (isSpam(conversation)) return setOf(InboxTab.Spam)
        if (conversation.isArchived) return setOf(InboxTab.Archive)
        if (!hasAssignedTab(conversation)) return setOf(InboxTab.Main)
        val own = assignedTabOf(conversation) ?: return setOf(InboxTab.Main)
        return setOf(own)
    }

    /** Tells in a list of all conversations where one of them is, if it is not just in the first tab. */
    fun placeOf(conversation: Conversation): String? = when {
        isSpam(conversation) -> "اسپم"
        conversation.isArchived -> "بایگانی"
        hasAssignedTab(conversation) -> assignedTabOf(conversation)?.let { InboxTab.label(it) }
        else -> null
    }
}

/** The words that mark a bank's message: its transactions and its one-time codes. */
private val bankWords = listOf(
    "بانک", "تراکنش", "موجودی", "مانده", "رمز پویا", "یکبار مصرف", "یکبارمصرف",
    "حواله", "واریز", "برداشت", "پایا", "ساتنا", "کارت به کارت",
)

/** The words that mark a system or announcement: codes for other services, offers and notices. */
private val systemWords = listOf(
    "کد تأیید", "کد تایید", "کد فعال", "فعال‌سازی", "فعال سازی", "اطلاع‌رسانی", "اطلاع رسانی",
    "تبلیغ", "عضویت", "سامانه", "ثبت‌نام", "ثبت نام", "اشتراک", "تخفیف", "حراج",
)

/** The sender names of the banks, as they arrive: latin, or the bank's own name in Persian. */
private val bankSenderWords = listOf(
    "bank", "melli", "mellat", "saderat", "tejarat", "sepah", "pasargad", "saman", "parsian",
    "maskan", "keshavarzi", "refah", "karafarin", "tourism", "sina",
    "بانک", "ملی", "ملت", "صادرات", "تجارت", "سپه", "پاسارگاد", "سامان", "پارسیان", "مسکن",
    "کشاورزی", "رفاه", "کارآفرین", "گردشگری", "سینا", "مهر",
)

internal fun containsBankWords(text: String): Boolean = bankWords.any { it in text }

internal fun containsSystemWords(text: String): Boolean = systemWords.any { it in text }

/**
 * The default category a conversation belongs to by what it is, with no group of one's own over it:
 * a bank by its sender or its words, a system by a sender that is no person, a chat when the two sides
 * have both sent. What fits none of these is in no category. This no longer sorts anything — a
 * conversation goes where the user puts it, and otherwise stays in the main tab — it only still says
 * what a sender is, so that muting a category can quiet its senders' notifications.
 */
internal fun autoTabOf(conversation: Conversation): InboxTab? {
    val address = conversation.address.trim()
    if (conversation.hasBankText || containsBankWords(conversation.lastMessage) ||
        bankSenderWords.any { it in address.lowercase() }
    ) {
        return InboxTab.Bank
    }
    if (isServiceAddress(address)) return InboxTab.Systems
    if (conversation.hasOutgoing && (conversation.hasIncoming || conversation.displayName != null)) return InboxTab.Chat
    if (conversation.hasSystemText || containsSystemWords(conversation.lastMessage)) return InboxTab.Systems
    return null
}

/** Whether an address is a service's, not a person's: a named sender, a service number, a landline. */
private fun isServiceAddress(address: String): Boolean {
    if (address.any { it.isLetter() }) return true
    val raw = address.trim()
    if (raw.startsWith("+")) return false
    val digits = raw.filter { it.isDigit() }
    if (digits.isEmpty()) return false
    val national = when {
        digits.startsWith("0098") -> digits.removePrefix("0098")
        digits.startsWith("98") && digits.length == 12 -> digits.removePrefix("98")
        else -> digits
    }
    if (national.startsWith("09") && national.length == 11) return false
    val servicePrefixes = listOf("1000", "2000", "3000", "5000", "7000", "9000", "999")
    return national.startsWith("0") || servicePrefixes.any { national.startsWith(it) }
}

/** The groups, stored on this device only. */
internal object ConversationGroupsRepository {
    private const val PREFERENCES_NAME = "sms_app_preferences"
    private const val GROUPS_KEY = "conversation_group_names"
    private const val ASSIGNMENTS_KEY = "conversation_group_assignments"
    private const val MUTED_GROUPS_KEY = "muted_conversation_groups"
    private const val GROUP_COLORS_KEY = "conversation_group_colors"
    private const val UNREAD_ONLY_TABS_KEY = "unread_only_tabs"
    private const val GROUP_ICONS_KEY = "conversation_group_icons"
    private const val HIDDEN_TABS_KEY = "hidden_tabs"
    private const val SPAM_KEY = "spam_conversations"

    /** The names of the other tabs. */
    private val reservedNames = setOf("همه", "اصلی", "بایگانی", "اسپم", "چت", "بانک", "سامانه‌ها")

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
                .associate { address -> conversationKey(address) to stored.optString(address) }
                .filterValues { it in names || it in InboxTab.defaultIds || it == InboxTab.NONE_ID },
            mutedNames = preferences.getStringSet(MUTED_GROUPS_KEY, null).orEmpty().toSet(),
            colors = runCatching { JSONObject(preferences.getString(GROUP_COLORS_KEY, null) ?: "{}") }.getOrDefault(JSONObject())
                .let { stored ->
                    stored.keys().asSequence()
                        .associateWith { key -> stored.optInt(key) }
                        .filterKeys { it in names || it in InboxTab.defaultIds }
                        .filterValues { it != 0 }
                },
            unreadOnlyTabs = preferences.getStringSet(UNREAD_ONLY_TABS_KEY, null).orEmpty()
                .filter { it == InboxTab.id(InboxTab.Main) || it == InboxTab.id(InboxTab.Archive) || it in names || it in InboxTab.defaultIds }
                .toSet(),
            icons = runCatching { JSONObject(preferences.getString(GROUP_ICONS_KEY, null) ?: "{}") }.getOrDefault(JSONObject())
                .let { stored ->
                    stored.keys().asSequence().associateWith { key -> stored.optString(key) }.filterKeys { it in names }
                },
            hiddenTabs = preferences.getStringSet(HIDDEN_TABS_KEY, null).orEmpty()
                .filter { it in names || it in InboxTab.defaultIds }
                .toSet(),
            spamKeys = preferences.getStringSet(SPAM_KEY, null).orEmpty().toSet(),
        )
    }

    private fun names(context: Context): List<String> {
        val stored = runCatching { JSONArray(preferences(context).getString(GROUPS_KEY, null) ?: "[]") }.getOrDefault(JSONArray())
        return List(stored.length()) { stored.optString(it).trim() }.filter(String::isNotEmpty).distinct()
    }

    fun isMuted(context: Context, address: String): Boolean {
        val groups = load(context)
        if (groups.groupOf[conversationKey(address)] in groups.mutedNames) return true
        val auto = SmsRepository.autoTabForAddress(context, address) ?: return false
        return InboxTab.id(auto) in groups.mutedNames
    }

    /** Whether a tab is switched on in the settings. */
    fun setTabVisible(context: Context, tab: InboxTab, visible: Boolean) {
        val hidden = load(context).hiddenTabs
        val id = InboxTab.id(tab)
        change(context) { putStringSet(HIDDEN_TABS_KEY, if (visible) hidden - id else hidden + id) }
    }

    /** Fails if the name is empty or belongs to another tab. */
    fun createGroup(context: Context, rawName: String, iconId: String = DEFAULT_CATEGORY_ICON_ID): Boolean {
        val name = rawName.trim()
        val names = names(context)
        if (!isFree(name, names)) return false
        val icons = load(context).icons
        change(context) {
            putNames(names + name)
            putString(GROUP_ICONS_KEY, JSONObject(icons + (name to iconId)).toString())
        }
        return true
    }

    /** Without a [groupName] the conversations are in no group then. */
    fun assignGroup(context: Context, addresses: Set<String>, groupName: String?) {
        val keys = addresses.mapTo(mutableSetOf(), ::conversationKey)
        val others = load(context).groupOf - keys
        change(context) { putAssignments(if (groupName == null) others else others + keys.associateWith { groupName }) }
    }

    /** The group keeps its conversations, its place and its settings. Fails if the name is empty or belongs to another tab. */
    fun renameGroup(context: Context, oldName: String, rawNewName: String, iconId: String? = null): Boolean {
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
            putStringSet(HIDDEN_TABS_KEY, groups.hiddenTabs.mapTo(mutableSetOf(), ::renamed))
            val icons = groups.icons.mapKeys { (name, _) -> renamed(name) }.toMutableMap()
            if (iconId != null) icons[newName] = iconId
            putString(GROUP_ICONS_KEY, JSONObject(icons).toString())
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
            putString(GROUP_ICONS_KEY, JSONObject(groups.icons - name).toString())
            putStringSet(HIDDEN_TABS_KEY, groups.hiddenTabs - name)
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

    /** Marks conversations as spam, or takes the mark off them: they leave every tab, or come back to their place. */
    fun setSpam(context: Context, addresses: Set<String>, spam: Boolean) {
        val keys = addresses.mapTo(mutableSetOf(), ::conversationKey)
        val current = preferences(context).getStringSet(SPAM_KEY, null).orEmpty()
        change(context) {
            putStringSet(SPAM_KEY, if (spam) current + keys else current - keys)
        }
    }

    /** Whether anything from this sender was marked as spam. */
    fun isSpam(context: Context, address: String): Boolean =
        conversationKey(address) in load(context).spamKeys

    fun setMuted(context: Context, name: String, muted: Boolean) {
        val mutedNames = load(context).mutedNames
        change(context) { putStringSet(MUTED_GROUPS_KEY, if (muted) mutedNames + name else mutedNames - name) }
    }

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
