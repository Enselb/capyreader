package com.capyreader.app.preferences

import android.content.SharedPreferences
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put

/**
 * Capy Reader B: saves the app preferences (Settings) to a JSON file and restores them,
 * so they survive a new install. Accounts, feeds and per-account options are not included:
 * OPML export covers feeds.
 */
object SettingsBackup {
    const val FILE_NAME = "capy-reader-b-settings.json"

    private const val FORMAT = "capy-reader-settings"
    private const val VERSION = 1

    // Tied to an account rather than to the reader's taste, or secret: the file is plain text
    private val excludedKeys = setOf("account_id", "article_filter") +
            SummaryProvider.entries.map { it.apiKeyPreference } +
            SummaryProvider.entries.map { it.usagePreference }

    private val json = Json { prettyPrint = true }

    class InvalidBackupError(message: String) : Exception(message)

    fun export(preferences: SharedPreferences): String = encode(preferences.all)

    /**
     * Writes the backup's values over the current ones and returns how many were restored.
     * Preferences missing from the backup keep their current value.
     */
    fun restore(
        backup: String,
        preferences: SharedPreferences,
    ): Int {
        val values = decode(backup)

        preferences.edit().apply {
            values.forEach { (key, value) ->
                @Suppress("UNCHECKED_CAST")
                when (value) {
                    is Boolean -> putBoolean(key, value)
                    is Int -> putInt(key, value)
                    is Long -> putLong(key, value)
                    is Float -> putFloat(key, value)
                    is String -> putString(key, value)
                    is Set<*> -> putStringSet(key, value as Set<String>)
                }
            }
        }.commit()

        return values.size
    }

    internal fun encode(values: Map<String, *>): String {
        val entries = buildJsonObject {
            values.toSortedMap()
                .filterKeys { it !in excludedKeys }
                .forEach { (key, value) ->
                    val entry = when (value) {
                        is Boolean -> typed("boolean", JsonPrimitive(value))
                        is Int -> typed("int", JsonPrimitive(value))
                        is Long -> typed("long", JsonPrimitive(value))
                        is Float -> typed("float", JsonPrimitive(value))
                        is String -> typed("string", JsonPrimitive(value))
                        is Set<*> -> typed(
                            "string_set",
                            buildJsonArray { value.filterIsInstance<String>().sorted().forEach { add(JsonPrimitive(it)) } },
                        )
                        else -> null
                    }

                    entry?.let { put(key, it) }
                }
        }

        val backup = buildJsonObject {
            put("format", FORMAT)
            put("version", VERSION)
            put("preferences", entries)
        }

        return json.encodeToString(JsonObject.serializer(), backup)
    }

    internal fun decode(backup: String): Map<String, Any> {
        val root = try {
            json.parseToJsonElement(backup).jsonObject
        } catch (e: Exception) {
            throw InvalidBackupError("Not a JSON object")
        }

        if (root["format"]?.jsonPrimitive?.content != FORMAT) {
            throw InvalidBackupError("Not a Capy Reader settings backup")
        }

        val entries = root["preferences"] as? JsonObject
            ?: throw InvalidBackupError("Missing preferences")

        return entries
            .filterKeys { it !in excludedKeys }
            .mapNotNull { (key, element) ->
                val entry = element as? JsonObject ?: return@mapNotNull null
                val value = entry["value"] ?: return@mapNotNull null

                val decoded: Any? = try {
                    when (entry["type"]?.jsonPrimitive?.content) {
                        "boolean" -> value.jsonPrimitive.boolean
                        "int" -> value.jsonPrimitive.int
                        "long" -> value.jsonPrimitive.long
                        "float" -> value.jsonPrimitive.float
                        "string" -> value.jsonPrimitive.content
                        "string_set" -> value.jsonArray.map { it.jsonPrimitive.content }.toSet()
                        else -> null
                    }
                } catch (e: Exception) {
                    null
                }

                decoded?.let { key to it }
            }
            .toMap()
    }

    private fun typed(
        type: String,
        value: JsonElement,
    ) = buildJsonObject {
        put("type", type)
        put("value", value)
    }
}
