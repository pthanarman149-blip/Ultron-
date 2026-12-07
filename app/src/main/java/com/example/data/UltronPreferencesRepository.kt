package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentPalette
import com.example.model.BackgroundStyle
import com.example.model.CardLook
import com.example.model.CentrepieceStyle
import com.example.model.ChronosWorkspacePreset
import com.example.model.DeepVocalProfile
import com.example.model.FontLook
import com.example.model.IntelligenceMode
import com.example.model.IotDeviceNode
import com.example.model.MemoryFact
import com.example.model.PersonaStyle
import com.example.model.SavedArtifact
import com.example.model.ThemePreset
import com.example.model.UltronAppearanceConfig
import com.example.model.UltronPreferences
import com.example.model.WorkspaceMood
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.ultronDataStore: DataStore<Preferences> by preferencesDataStore(name = "ultron_preferences")

class UltronPreferencesRepository(private val context: Context) {
    private object Keys {
        val ACTIVE_MOOD = stringPreferencesKey("active_mood")
        val PERSONA_STYLE = stringPreferencesKey("persona_style")
        val INTELLIGENCE_MODE = stringPreferencesKey("intelligence_mode")
        val GUJARAT_LOCATION = stringPreferencesKey("gujarat_location")
        val ACTIVE_LOCAL_MODEL_PATH = stringPreferencesKey("active_local_model_path")
        val ACTIVE_LOCAL_MODEL_NAME = stringPreferencesKey("active_local_model_name")
        val LLAMAFILE_ENDPOINT = stringPreferencesKey("llamafile_endpoint")
        val HF_CLOUD_MODEL = stringPreferencesKey("hf_cloud_model")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val HANDS_FREE_CONTINUOUS = booleanPreferencesKey("hands_free_continuous")
        val SENTINEL_24X7 = booleanPreferencesKey("sentinel_24x7")
        val WAKE_WORD = booleanPreferencesKey("wake_word")
        val DIRECT_VOICE_NO_WAKE = booleanPreferencesKey("direct_voice_no_wake")
        val START_ON_BOOT = booleanPreferencesKey("start_on_boot")
        val DEEP_VOCAL_PROFILE = stringPreferencesKey("deep_vocal_profile")
        val VOCAL_PITCH = floatPreferencesKey("vocal_pitch")
        val VOCAL_RATE = floatPreferencesKey("vocal_rate")
        val CHRONOS_PRESET = stringPreferencesKey("chronos_preset")
        val MINORITY_PROXIMITY = booleanPreferencesKey("minority_proximity")
        val MINORITY_SHAKE = booleanPreferencesKey("minority_shake")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val FONT_LOOK = stringPreferencesKey("font_look")
        val CARD_LOOK = stringPreferencesKey("card_look")
        val CENTREPIECE = stringPreferencesKey("centrepiece")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val CORNER_RADIUS = intPreferencesKey("corner_radius")
        val GLOW_INTENSITY = floatPreferencesKey("glow_intensity")
        val MEMORIES_JSON = stringPreferencesKey("memories_json")
        val ARTIFACTS_JSON = stringPreferencesKey("artifacts_json")
        val IOT_NODES_JSON = stringPreferencesKey("iot_nodes_json")
    }

    val preferencesFlow: Flow<UltronPreferences> = context.ultronDataStore.data.map { prefs ->
        val appearance = UltronAppearanceConfig(
            themePreset = ThemePreset.entries.firstOrNull { it.id == prefs[Keys.THEME_PRESET] }
                ?: ThemePreset.MODERN,
            accent = AccentPalette.entries.firstOrNull { it.id == prefs[Keys.ACCENT_PALETTE] }
                ?: AccentPalette.CYAN,
            fontLook = FontLook.entries.firstOrNull { it.id == prefs[Keys.FONT_LOOK] }
                ?: FontLook.CLEAN,
            cardLook = CardLook.entries.firstOrNull { it.id == prefs[Keys.CARD_LOOK] }
                ?: CardLook.CLEAN,
            centrepiece = CentrepieceStyle.entries.firstOrNull { it.id == prefs[Keys.CENTREPIECE] }
                ?: CentrepieceStyle.PARTICLE_ORB,
            background = BackgroundStyle.entries.firstOrNull { it.id == prefs[Keys.BACKGROUND_STYLE] }
                ?: BackgroundStyle.DEPTH_3D,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 16,
            glowIntensity = prefs[Keys.GLOW_INTENSITY] ?: 0.65f
        )

        val vocalProfile = DeepVocalProfile.entries.firstOrNull { it.id == prefs[Keys.DEEP_VOCAL_PROFILE] }
            ?: DeepVocalProfile.ULTRON_DEEP

        UltronPreferences(
            activeMood = WorkspaceMood.entries.firstOrNull { it.id == prefs[Keys.ACTIVE_MOOD] }
                ?: WorkspaceMood.TACTICAL_FOCUS,
            personaStyle = PersonaStyle.entries.firstOrNull { it.id == prefs[Keys.PERSONA_STYLE] }
                ?: PersonaStyle.ULTRON_PRIME,
            intelligenceMode = IntelligenceMode.entries.firstOrNull { it.id == prefs[Keys.INTELLIGENCE_MODE] }
                ?: IntelligenceMode.AUTO,
            gujaratLocation = prefs[Keys.GUJARAT_LOCATION]?.takeIf { it.isNotBlank() } ?: "Ahmedabad",
            activeLocalModelPath = prefs[Keys.ACTIVE_LOCAL_MODEL_PATH].orEmpty(),
            activeLocalModelName = prefs[Keys.ACTIVE_LOCAL_MODEL_NAME].orEmpty(),
            llamafileEndpoint = prefs[Keys.LLAMAFILE_ENDPOINT]?.takeIf { it.isNotBlank() }
                ?: "http://127.0.0.1:8080/v1",
            huggingFaceCloudModel = prefs[Keys.HF_CLOUD_MODEL]?.takeIf { it.isNotBlank() }
                ?: "Qwen/Qwen3-4B-Instruct-2507",
            autoSpeakEnabled = prefs[Keys.AUTO_SPEAK] ?: true,
            handsFreeContinuousEnabled = prefs[Keys.HANDS_FREE_CONTINUOUS] ?: true,
            sentinel24x7Enabled = prefs[Keys.SENTINEL_24X7] ?: false,
            wakeWordEnabled = prefs[Keys.WAKE_WORD] ?: true,
            directVoiceNoWakeWord = prefs[Keys.DIRECT_VOICE_NO_WAKE] ?: false,
            startOnBootEnabled = prefs[Keys.START_ON_BOOT] ?: false,
            deepVocalProfile = vocalProfile,
            vocalPitch = prefs[Keys.VOCAL_PITCH] ?: vocalProfile.pitch,
            vocalRate = prefs[Keys.VOCAL_RATE] ?: vocalProfile.rate,
            activeChronosPreset = ChronosWorkspacePreset.entries.firstOrNull { it.id == prefs[Keys.CHRONOS_PRESET] }
                ?: ChronosWorkspacePreset.CODING,
            minorityProximityEnabled = prefs[Keys.MINORITY_PROXIMITY] ?: false,
            minorityShakeEnabled = prefs[Keys.MINORITY_SHAKE] ?: false,
            appearance = appearance,
            memories = decodeMemories(prefs[Keys.MEMORIES_JSON]),
            artifacts = decodeArtifacts(prefs[Keys.ARTIFACTS_JSON]),
            iotNodes = decodeIotNodes(prefs[Keys.IOT_NODES_JSON])
        )
    }

    suspend fun setActiveMood(mood: WorkspaceMood) {
        context.ultronDataStore.edit { it[Keys.ACTIVE_MOOD] = mood.id }
    }

    suspend fun setPersonaStyle(style: PersonaStyle) {
        context.ultronDataStore.edit { it[Keys.PERSONA_STYLE] = style.id }
    }

    suspend fun setIntelligenceMode(mode: IntelligenceMode) {
        context.ultronDataStore.edit { it[Keys.INTELLIGENCE_MODE] = mode.id }
    }

    suspend fun setGujaratLocation(location: String) {
        val clean = location.trim().ifBlank { "Ahmedabad" }
        context.ultronDataStore.edit { it[Keys.GUJARAT_LOCATION] = clean }
    }

    suspend fun setActiveLocalModel(path: String, name: String) {
        context.ultronDataStore.edit {
            it[Keys.ACTIVE_LOCAL_MODEL_PATH] = path
            it[Keys.ACTIVE_LOCAL_MODEL_NAME] = name
        }
    }

    suspend fun setLlamafileEndpoint(url: String) {
        val clean = url.trim().ifBlank { "http://127.0.0.1:8080/v1" }
        context.ultronDataStore.edit { it[Keys.LLAMAFILE_ENDPOINT] = clean }
    }

    suspend fun setHuggingFaceCloudModel(modelId: String) {
        val clean = modelId.trim().ifBlank { "Qwen/Qwen3-4B-Instruct-2507" }
        context.ultronDataStore.edit { it[Keys.HF_CLOUD_MODEL] = clean }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.ultronDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setHandsFreeContinuous(enabled: Boolean) {
        context.ultronDataStore.edit { it[Keys.HANDS_FREE_CONTINUOUS] = enabled }
    }

    suspend fun setSentinel24x7(enabled: Boolean) {
        context.ultronDataStore.edit { it[Keys.SENTINEL_24X7] = enabled }
    }

    suspend fun setWakeWord(enabled: Boolean) {
        context.ultronDataStore.edit { it[Keys.WAKE_WORD] = enabled }
    }

    suspend fun setDirectVoiceNoWake(enabled: Boolean) {
        context.ultronDataStore.edit { it[Keys.DIRECT_VOICE_NO_WAKE] = enabled }
    }

    suspend fun setStartOnBoot(enabled: Boolean) {
        context.ultronDataStore.edit { it[Keys.START_ON_BOOT] = enabled }
    }

    suspend fun setDeepVocal(profile: DeepVocalProfile, pitch: Float = profile.pitch, rate: Float = profile.rate) {
        context.ultronDataStore.edit {
            it[Keys.DEEP_VOCAL_PROFILE] = profile.id
            it[Keys.VOCAL_PITCH] = pitch.coerceIn(0.55f, 1.5f)
            it[Keys.VOCAL_RATE] = rate.coerceIn(0.6f, 1.6f)
        }
    }

    suspend fun setChronosPreset(preset: ChronosWorkspacePreset) {
        context.ultronDataStore.edit {
            it[Keys.CHRONOS_PRESET] = preset.id
            it[Keys.ACTIVE_MOOD] = preset.targetMood.id
        }
    }

    suspend fun setMinorityGestures(proximityEnabled: Boolean, shakeEnabled: Boolean) {
        context.ultronDataStore.edit {
            it[Keys.MINORITY_PROXIMITY] = proximityEnabled
            it[Keys.MINORITY_SHAKE] = shakeEnabled
        }
    }

    suspend fun upsertIotNode(node: IotDeviceNode) {
        context.ultronDataStore.edit { prefs ->
            val current = decodeIotNodes(prefs[Keys.IOT_NODES_JSON]).filterNot { it.id == node.id }.toMutableList()
            current.add(0, node)
            prefs[Keys.IOT_NODES_JSON] = encodeIotNodes(current.take(20))
        }
    }

    suspend fun removeIotNode(id: String) {
        context.ultronDataStore.edit { prefs ->
            val next = decodeIotNodes(prefs[Keys.IOT_NODES_JSON]).filterNot { it.id == id }
            prefs[Keys.IOT_NODES_JSON] = encodeIotNodes(next)
        }
    }

    suspend fun updateAppearance(transform: (UltronAppearanceConfig) -> UltronAppearanceConfig) {
        context.ultronDataStore.edit { prefs ->
            val current = UltronAppearanceConfig(
                themePreset = ThemePreset.entries.firstOrNull { it.id == prefs[Keys.THEME_PRESET] }
                    ?: ThemePreset.MODERN,
                accent = AccentPalette.entries.firstOrNull { it.id == prefs[Keys.ACCENT_PALETTE] }
                    ?: AccentPalette.CYAN,
                fontLook = FontLook.entries.firstOrNull { it.id == prefs[Keys.FONT_LOOK] }
                    ?: FontLook.CLEAN,
                cardLook = CardLook.entries.firstOrNull { it.id == prefs[Keys.CARD_LOOK] }
                    ?: CardLook.CLEAN,
                centrepiece = CentrepieceStyle.entries.firstOrNull { it.id == prefs[Keys.CENTREPIECE] }
                    ?: CentrepieceStyle.PARTICLE_ORB,
                background = BackgroundStyle.entries.firstOrNull { it.id == prefs[Keys.BACKGROUND_STYLE] }
                    ?: BackgroundStyle.DEPTH_3D,
                cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 16,
                glowIntensity = prefs[Keys.GLOW_INTENSITY] ?: 0.65f
            )
            val next = transform(current)
            prefs[Keys.THEME_PRESET] = next.themePreset.id
            prefs[Keys.ACCENT_PALETTE] = next.accent.id
            prefs[Keys.FONT_LOOK] = next.fontLook.id
            prefs[Keys.CARD_LOOK] = next.cardLook.id
            prefs[Keys.CENTREPIECE] = next.centrepiece.id
            prefs[Keys.BACKGROUND_STYLE] = next.background.id
            prefs[Keys.CORNER_RADIUS] = next.cornerRadiusDp
            prefs[Keys.GLOW_INTENSITY] = next.glowIntensity
        }
    }

    suspend fun resetAppearanceDefaults() {
        updateAppearance { UltronAppearanceConfig() }
    }

    suspend fun addMemory(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        context.ultronDataStore.edit { prefs ->
            val list = decodeMemories(prefs[Keys.MEMORIES_JSON]).toMutableList()
            if (list.none { it.text.equals(clean, ignoreCase = true) }) {
                list.add(
                    0,
                    MemoryFact(
                        id = "mem_${System.currentTimeMillis()}",
                        text = clean,
                        createdAtMs = System.currentTimeMillis()
                    )
                )
            }
            prefs[Keys.MEMORIES_JSON] = encodeMemories(list.take(50))
        }
    }

    suspend fun removeMemory(id: String) {
        context.ultronDataStore.edit { prefs ->
            val list = decodeMemories(prefs[Keys.MEMORIES_JSON]).filterNot { it.id == id }
            prefs[Keys.MEMORIES_JSON] = encodeMemories(list)
        }
    }

    suspend fun saveArtifact(title: String, content: String) {
        val cleanContent = content.trim()
        if (cleanContent.isBlank()) return
        context.ultronDataStore.edit { prefs ->
            val list = decodeArtifacts(prefs[Keys.ARTIFACTS_JSON]).toMutableList()
            list.add(
                0,
                SavedArtifact(
                    id = "art_${System.currentTimeMillis()}",
                    title = title.trim().ifBlank { "Ultron Note" },
                    content = cleanContent,
                    createdAtMs = System.currentTimeMillis()
                )
            )
            prefs[Keys.ARTIFACTS_JSON] = encodeArtifacts(list.take(40))
        }
    }

    suspend fun removeArtifact(id: String) {
        context.ultronDataStore.edit { prefs ->
            val list = decodeArtifacts(prefs[Keys.ARTIFACTS_JSON]).filterNot { it.id == id }
            prefs[Keys.ARTIFACTS_JSON] = encodeArtifacts(list)
        }
    }

    private fun decodeMemories(raw: String?): List<MemoryFact> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val id = obj.optString("id")
                val text = obj.optString("text")
                val ts = obj.optLong("ts", 0L)
                if (id.isNotBlank() && text.isNotBlank()) MemoryFact(id, text, ts) else null
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeMemories(list: List<MemoryFact>): String {
        val arr = JSONArray()
        list.forEach { fact ->
            arr.put(
                JSONObject().apply {
                    put("id", fact.id)
                    put("text", fact.text)
                    put("ts", fact.createdAtMs)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeArtifacts(raw: String?): List<SavedArtifact> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val id = obj.optString("id")
                val title = obj.optString("title")
                val content = obj.optString("content")
                val ts = obj.optLong("ts", 0L)
                if (id.isNotBlank() && content.isNotBlank()) SavedArtifact(id, title, content, ts) else null
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeArtifacts(list: List<SavedArtifact>): String {
        val arr = JSONArray()
        list.forEach { art ->
            arr.put(
                JSONObject().apply {
                    put("id", art.id)
                    put("title", art.title)
                    put("content", art.content)
                    put("ts", art.createdAtMs)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeIotNodes(raw: String?): List<IotDeviceNode> {
        if (raw.isNullOrBlank()) return defaultIotNodes()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val id = obj.optString("id")
                val name = obj.optString("name")
                val url = obj.optString("url")
                if (id.isNotBlank() && name.isNotBlank()) {
                    IotDeviceNode(
                        id = id,
                        name = name,
                        room = obj.optString("room", "Command Room"),
                        webhookUrl = url,
                        method = obj.optString("method", "POST"),
                        payloadJson = obj.optString("payload", """{"power":"toggle"}"""),
                        lastStatus = obj.optString("status", "Standby")
                    )
                } else null
            }
        } catch (_: Exception) {
            defaultIotNodes()
        }
    }

    private fun encodeIotNodes(list: List<IotDeviceNode>): String {
        val arr = JSONArray()
        list.forEach { node ->
            arr.put(
                JSONObject().apply {
                    put("id", node.id)
                    put("name", node.name)
                    put("room", node.room)
                    put("url", node.webhookUrl)
                    put("method", node.method)
                    put("payload", node.payloadJson)
                    put("status", node.lastStatus)
                }
            )
        }
        return arr.toString()
    }

    private fun defaultIotNodes(): List<IotDeviceNode> = listOf(
        IotDeviceNode(
            id = "iot_desk_lights",
            name = "Desk Ambient Strip (WLED/ESP32)",
            room = "Workspace",
            webhookUrl = "http://192.168.1.50/win&T=2",
            method = "GET",
            payloadJson = "",
            lastStatus = "Configure local IP"
        ),
        IotDeviceNode(
            id = "iot_home_assistant",
            name = "Smart Room Relay (Webhook)",
            room = "Command Center",
            webhookUrl = "http://192.168.1.100:8123/api/webhook/ultron_room",
            method = "POST",
            payloadJson = """{"state":"toggle"}""",
            lastStatus = "Configure HA IP"
        )
    )
}
