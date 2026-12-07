package com.example.data

import android.content.Context
import com.example.model.DeviceActionType
import com.example.model.PrometheusPlugin
import com.example.model.PrometheusPluginStep
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Project Prometheus — Hot-reloadable Drop-In Action/Plugin Synthesis Engine for Android.
 * Equivalent to core/action_loader.py, core/plugin_loader.py & actions/self_evolution.py.
 */
class PrometheusPluginManager(context: Context) {

    private val pluginsDir: File = File(context.applicationContext.filesDir, "ultron_plugins").apply {
        mkdirs()
    }

    private val _plugins = MutableStateFlow<List<PrometheusPlugin>>(emptyList())
    val plugins: StateFlow<List<PrometheusPlugin>> = _plugins.asStateFlow()

    init {
        seedDefaultPluginsIfEmpty()
        reloadFromDisk()
    }

    fun reloadFromDisk(): Int {
        val loaded = pluginsDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".json", ignoreCase = true) }
            ?.mapNotNull { file ->
                try {
                    decodePlugin(file.readText())
                } catch (_: Exception) {
                    null
                }
            }
            ?.sortedByDescending { it.updatedAtMs }
            .orEmpty()
        _plugins.value = loaded
        return loaded.size
    }

    fun savePlugin(plugin: PrometheusPlugin) {
        val safeId = plugin.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(pluginsDir, "$safeId.json")
        file.writeText(encodePlugin(plugin.copy(updatedAtMs = System.currentTimeMillis())))
        reloadFromDisk()
    }

    fun togglePlugin(id: String) {
        val target = _plugins.value.firstOrNull { it.id == id } ?: return
        savePlugin(target.copy(enabled = !target.enabled))
    }

    fun deletePlugin(id: String) {
        val safeId = id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        runCatching { File(pluginsDir, "$safeId.json").delete() }
        reloadFromDisk()
    }

    fun matchTrigger(userCommand: String): PrometheusPlugin? {
        val lower = userCommand.lowercase().trim()
        if (lower.isBlank()) return null
        return _plugins.value.firstOrNull { plugin ->
            plugin.enabled &&
                plugin.triggerPhrase.isNotBlank() &&
                lower.contains(plugin.triggerPhrase.lowercase().trim())
        }
    }

    private fun seedDefaultPluginsIfEmpty() {
        val existing = pluginsDir.listFiles()?.any { it.name.endsWith(".json") } == true
        if (existing) return

        val defaults = listOf(
            PrometheusPlugin(
                id = "plugin_night_sentry",
                name = "Night Sentry Torch & Lock",
                triggerPhrase = "night sentinel",
                description = "Dims brightness to 30%, switches ringer to Vibrate, and refreshes telemetry.",
                enabled = true,
                steps = listOf(
                    PrometheusPluginStep(DeviceActionType.BRIGHTNESS_30),
                    PrometheusPluginStep(DeviceActionType.RINGER_VIBRATE),
                    PrometheusPluginStep(DeviceActionType.RUN_DIAGNOSTIC)
                ),
                updatedAtMs = System.currentTimeMillis()
            ),
            PrometheusPlugin(
                id = "plugin_morning_brief",
                name = "Morning Briefing Boost",
                triggerPhrase = "morning protocol",
                description = "Sets brightness to 80%, restores Normal ringer, and opens Browser.",
                enabled = true,
                steps = listOf(
                    PrometheusPluginStep(DeviceActionType.BRIGHTNESS_80),
                    PrometheusPluginStep(DeviceActionType.RINGER_NORMAL),
                    PrometheusPluginStep(DeviceActionType.WEB_SEARCH, "India Gujarat news today")
                ),
                updatedAtMs = System.currentTimeMillis() - 1000L
            )
        )
        defaults.forEach { savePlugin(it) }
    }

    private fun encodePlugin(plugin: PrometheusPlugin): String {
        return JSONObject().apply {
            put("id", plugin.id)
            put("name", plugin.name)
            put("triggerPhrase", plugin.triggerPhrase)
            put("description", plugin.description)
            put("enabled", plugin.enabled)
            put("updatedAtMs", plugin.updatedAtMs)
            put("steps", JSONArray().apply {
                plugin.steps.forEach { step ->
                    put(JSONObject().apply {
                        put("actionType", step.actionType.name)
                        if (step.parameter != null) put("parameter", step.parameter)
                    })
                }
            })
        }.toString(2)
    }

    private fun decodePlugin(raw: String): PrometheusPlugin? {
        val obj = JSONObject(raw)
        val id = obj.optString("id")
        val name = obj.optString("name")
        if (id.isBlank() || name.isBlank()) return null
        val stepsArr = obj.optJSONArray("steps") ?: JSONArray()
        val steps = (0 until stepsArr.length()).mapNotNull { i ->
            val s = stepsArr.optJSONObject(i) ?: return@mapNotNull null
            val type = DeviceActionType.entries.firstOrNull { it.name == s.optString("actionType") }
                ?: return@mapNotNull null
            val param = s.optString("parameter").takeIf { it.isNotBlank() }
            PrometheusPluginStep(type, param)
        }
        return PrometheusPlugin(
            id = id,
            name = name,
            triggerPhrase = obj.optString("triggerPhrase"),
            description = obj.optString("description"),
            enabled = obj.optBoolean("enabled", true),
            steps = steps,
            updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
        )
    }
}
