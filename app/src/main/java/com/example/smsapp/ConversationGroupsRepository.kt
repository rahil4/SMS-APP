package com.example.smsapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal object ConversationGroupsRepository {
    private const val PREFERENCES_NAME = "sms_app_preferences"
    private const val GROUPS_KEY = "conversation_group_names"
    private const val ASSIGNMENTS_KEY = "conversation_group_assignments"
    private const val ALL_GROUP_NAME = "همه"

    fun loadGroups(context: Context): List<String> {
        val json = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .getString(GROUPS_KEY, "[]")
            .orEmpty()
        val array = runCatching { JSONArray(json) }.getOrDefault(JSONArray())
        return buildList {
            for (index in 0 until array.length()) {
                array.optString(index).trim().takeIf(String::isNotBlank)?.let(::add)
            }
        }.distinct()
    }

    fun loadAssignments(context: Context): Map<String, String> {
        val json = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .getString(ASSIGNMENTS_KEY, "{}")
            .orEmpty()
        val objectValue = runCatching { JSONObject(json) }.getOrDefault(JSONObject())
        return buildMap {
            val keys = objectValue.keys()
            while (keys.hasNext()) {
                val address = keys.next()
                objectValue.optString(address).trim().takeIf(String::isNotBlank)?.let { put(address, it) }
            }
        }
    }

    fun createGroup(context: Context, rawName: String): Boolean {
        val name = rawName.trim()
        if (name.isBlank() || name == ALL_GROUP_NAME) return false
        val groups = loadGroups(context)
        if (groups.any { it.equals(name, ignoreCase = true) }) return false
        saveGroups(context, groups + name)
        return true
    }

    fun assignGroup(context: Context, addresses: Set<String>, groupName: String?) {
        val keys = addresses.mapTo(mutableSetOf(), ::conversationKey)
        val others = loadAssignments(context).filterKeys { conversationKey(it) !in keys }
        saveAssignments(context, if (groupName.isNullOrBlank()) others else others + keys.associateWith { groupName })
    }

    fun renameGroup(context: Context, oldName: String, rawNewName: String): Boolean {
        val existingName = oldName.trim()
        val newName = rawNewName.trim()
        val groups = loadGroups(context)
        if (existingName !in groups || newName.isBlank() || newName == ALL_GROUP_NAME) return false
        if (groups.any { it != existingName && it.equals(newName, ignoreCase = true) }) return false
        if (newName == existingName) return true

        saveGroups(context, groups.map { if (it == existingName) newName else it })
        val assignments = loadAssignments(context).mapValues { (_, groupName) ->
            if (groupName == existingName) newName else groupName
        }
        saveAssignments(context, assignments)
        return true
    }

    fun deleteGroup(context: Context, groupName: String): Boolean {
        val name = groupName.trim()
        if (name.isBlank() || name == ALL_GROUP_NAME) return false
        val groups = loadGroups(context)
        if (name !in groups) return false
        saveGroups(context, groups.filterNot { it == name })
        saveAssignments(context, loadAssignments(context).filterValues { it != name })
        return true
    }

    private fun saveGroups(context: Context, groups: List<String>) {
        val array = JSONArray()
        groups.forEach(array::put)
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(GROUPS_KEY, array.toString())
            .apply()
    }

    private fun saveAssignments(context: Context, assignments: Map<String, String>) {
        val objectValue = JSONObject()
        assignments.forEach { (address, groupName) -> objectValue.put(address, groupName) }
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(ASSIGNMENTS_KEY, objectValue.toString())
            .apply()
    }
}
