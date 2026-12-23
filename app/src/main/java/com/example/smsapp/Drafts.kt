package com.example.smsapp

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

/** A message that was typed but not sent, with the SIM that was chosen for it. */
internal data class Draft(val address: String, val text: String, val subscriptionId: Int?, val changedAt: Long) {
    fun serialize(): String = JSONObject()
        .put("address", address)
        .put("text", text)
        .put("subscriptionId", subscriptionId)
        .put("changedAt", changedAt)
        .toString()

    companion object {
        fun parse(value: String): Draft? = runCatching {
            val json = JSONObject(value)
            Draft(
                address = json.getString("address"),
                text = json.getString("text"),
                subscriptionId = if (json.has("subscriptionId")) json.getInt("subscriptionId") else null,
                changedAt = json.getLong("changedAt"),
            )
        }.getOrNull()
    }
}

/**
 * The drafts, stored on this device only. A conversation has one, however its number is written. The trash has its own: a deleted
 * conversation takes its draft along, and what comes from the same number later starts without one.
 */
internal object Drafts {
    private const val PREFERENCES_NAME = "drafts"
    private const val TRASH_PREFERENCES_NAME = "trashed_drafts"

    /** Stands for the address of a new message that has no recipient or several. That is no conversation, so no list shows it. */
    const val NEW_MESSAGE = ""

    /** Compose does not notice that a preference has changed. What reads a draft also reads this, so it is drawn again. */
    private var lastChange by mutableStateOf(Any())

    fun get(context: Context, address: String, inTrash: Boolean = false): Draft? =
        preferences(context, inTrash).getString(conversationKey(address), null)?.let(Draft::parse)

    /** The drafts for a list, by [Conversation.key]. Spaces alone stay in the text field, but there is nothing to show of them. */
    fun all(context: Context, inTrash: Boolean): Map<String, Draft> =
        (preferences(context, inTrash).all.keys - NEW_MESSAGE)
            .mapNotNull { key -> get(context, key, inTrash)?.takeIf { it.text.isNotBlank() }?.let { key to it } }
            .toMap()

    /** An empty text removes the draft. */
    fun set(context: Context, address: String, text: String, subscriptionId: Int?, inTrash: Boolean = false) {
        if (text.isEmpty()) remove(context, address, inTrash)
        else store(context, Draft(address, text, subscriptionId, System.currentTimeMillis()), inTrash)
    }

    fun remove(context: Context, address: String, inTrash: Boolean = false) =
        change(context, inTrash) { remove(conversationKey(address)) }

    /**
     * Takes the text of a new message to its new recipient. What was written before [since], when the message was started, is the
     * draft of that conversation and stays there as well.
     */
    fun move(context: Context, from: String, to: String, since: Long) {
        if (conversationKey(from) == conversationKey(to)) return
        val draft = get(context, from) ?: return
        if (draft.changedAt >= since) remove(context, from)
        add(context, draft.copy(address = to, changedAt = System.currentTimeMillis()), inTrash = false)
    }

    /** What was sent is no draft any more. A recipient's older draft with another text stays. */
    fun onSent(context: Context, addresses: List<String>, body: String) {
        for (address in addresses + NEW_MESSAGE) for (inTrash in listOf(false, true)) {
            if (get(context, address, inTrash)?.text?.trim() == body) remove(context, address, inTrash)
        }
    }

    /** Conversations go to the trash or come back, and their drafts with them. */
    fun transfer(context: Context, addresses: Collection<String>, toTrash: Boolean) = addresses.forEach { address ->
        val draft = get(context, address, inTrash = !toTrash) ?: return@forEach
        remove(context, address, inTrash = !toTrash)
        add(context, draft, inTrash = toTrash)
    }

    /** There can be a draft already. Then both texts stay, the later one below, so nothing that was typed is lost. */
    private fun add(context: Context, draft: Draft, inTrash: Boolean) {
        val texts = listOfNotNull(get(context, draft.address, inTrash), draft).filter { it.text.isNotBlank() }.sortedBy { it.changedAt }
        val newest = texts.lastOrNull() ?: return
        val text = texts.map { it.text }.reduce { older, newer -> if (older in newer) newer else "$older\n$newer" }
        store(context, newest.copy(text = text), inTrash)
    }

    private fun store(context: Context, draft: Draft, inTrash: Boolean) =
        change(context, inTrash) { putString(conversationKey(draft.address), draft.serialize()) }

    private fun change(context: Context, inTrash: Boolean, change: SharedPreferences.Editor.() -> Unit) {
        preferences(context, inTrash).edit().apply(change).apply()
        lastChange = Any()
    }

    private fun preferences(context: Context, inTrash: Boolean): SharedPreferences {
        lastChange
        return context.getSharedPreferences(if (inTrash) TRASH_PREFERENCES_NAME else PREFERENCES_NAME, Context.MODE_PRIVATE)
    }
}

/**
 * Puts the drafts into a list that can be older than they are. As in Textra, a conversation with a draft stands where a message of
 * that time would be.
 */
internal fun List<Conversation>.withDrafts(drafts: Map<String, Draft>): List<Conversation> =
    mapNotNull { conversation ->
        val draft = drafts[conversation.key]
        when {
            draft != null -> conversation.copy(draft = draft.text, date = maxOf(conversation.date, draft.changedAt))
            conversation.hasMessages -> conversation
            else -> null
        }
    }.sortedWith(compareByDescending(Conversation::isPinned).thenByDescending(Conversation::date))
