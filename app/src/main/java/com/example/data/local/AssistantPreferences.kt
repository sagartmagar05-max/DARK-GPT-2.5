package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ChatPersonality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.assistantDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dark_gpt_prefs"
)

enum class VoiceLocaleOption(val code: String, val label: String, val firestoreKey: String) {
    ENGLISH("en-US", "English", "ENGLISH"),
    NEPALI("ne-NP", "Nepali", "NEPALI"),
    HINDI("hi-IN", "Hindi", "HINDI"),
    JAPANESE("ja-JP", "Japanese", "JAPANESE"),
    AUTO("auto", "Auto", "AUTO")
}

enum class VoiceGenderOption(val code: String, val label: String) {
    FEMALE("female", "Girl / Female"),
    NEUTRAL("neutral", "Neutral")
}

enum class ChatFontSizeOption(val label: String, val bodySp: Int) {
    SMALL("Small", 13),
    MEDIUM("Medium", 15),
    LARGE("Large", 17)
}

data class AssistantSettings(
    val ttsEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val voiceLocale: VoiceLocaleOption = VoiceLocaleOption.ENGLISH,
    val voiceGender: VoiceGenderOption = VoiceGenderOption.FEMALE,
    val personality: ChatPersonality = ChatPersonality.DARK_ASSISTANT,
    val fontSize: ChatFontSizeOption = ChatFontSizeOption.MEDIUM
)

class AssistantPreferences(private val context: Context) {
    private object Keys {
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val VOICE_LOCALE = stringPreferencesKey("voice_locale")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val PERSONALITY = stringPreferencesKey("personality")
        val FONT_SIZE = stringPreferencesKey("font_size")
    }

    val settingsFlow: Flow<AssistantSettings> = context.assistantDataStore.data.map { prefs ->
        val localeCode = prefs[Keys.VOICE_LOCALE] ?: VoiceLocaleOption.ENGLISH.code
        val locale = VoiceLocaleOption.entries.firstOrNull { it.code == localeCode }
            ?: VoiceLocaleOption.ENGLISH
        val genderCode = prefs[Keys.VOICE_GENDER] ?: VoiceGenderOption.FEMALE.code
        val gender = VoiceGenderOption.entries.firstOrNull { it.code == genderCode }
            ?: VoiceGenderOption.FEMALE
        val personality = ChatPersonality.fromRaw(prefs[Keys.PERSONALITY])
        val fontSize = ChatFontSizeOption.entries.firstOrNull { it.name == prefs[Keys.FONT_SIZE] }
            ?: ChatFontSizeOption.MEDIUM
        AssistantSettings(
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            voiceLocale = locale,
            voiceGender = gender,
            personality = personality,
            fontSize = fontSize
        )
    }

    suspend fun setTtsEnabled(enabled: Boolean) {
        context.assistantDataStore.edit { it[Keys.TTS_ENABLED] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.assistantDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setVoiceLocale(option: VoiceLocaleOption) {
        context.assistantDataStore.edit { it[Keys.VOICE_LOCALE] = option.code }
    }

    suspend fun setVoiceGender(option: VoiceGenderOption) {
        context.assistantDataStore.edit { it[Keys.VOICE_GENDER] = option.code }
    }

    suspend fun setPersonality(personality: ChatPersonality) {
        context.assistantDataStore.edit { it[Keys.PERSONALITY] = personality.name }
    }

    suspend fun setFontSize(fontSize: ChatFontSizeOption) {
        context.assistantDataStore.edit { it[Keys.FONT_SIZE] = fontSize.name }
    }
}
