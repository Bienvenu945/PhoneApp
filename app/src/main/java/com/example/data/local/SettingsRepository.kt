package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.AvatarStyle
import com.example.ui.theme.DigitScale
import com.example.ui.theme.GlassIntensity
import com.example.ui.theme.ObsidianSettings
import com.example.ui.theme.StartTab
import com.example.ui.theme.SurfaceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.obsidianPrefsDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "obsidian_settings")

class SettingsRepository(private val context: Context) {

  private object Keys {
    val SURFACE_MODE = stringPreferencesKey("surface_mode")
    val GLASS_INTENSITY = stringPreferencesKey("glass_intensity")
    val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
    val DIGIT_SCALE = stringPreferencesKey("digit_scale")
    val AVATAR_STYLE = stringPreferencesKey("avatar_style")
    val REDUCED_TRANSPARENCY = booleanPreferencesKey("reduced_transparency")
    val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
    val START_TAB = stringPreferencesKey("start_tab")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val CONFIRM_BEFORE_CALL = booleanPreferencesKey("confirm_before_call")
    val T9_ENABLED = booleanPreferencesKey("t9_enabled")
    val FREQUENT_ENABLED = booleanPreferencesKey("frequent_contacts_enabled")
    val POST_CALL_SUMMARY = booleanPreferencesKey("post_call_summary_enabled")
    val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
  }

  val settingsFlow: Flow<ObsidianSettings> =
    context.obsidianPrefsDataStore.data.map { prefs ->
      ObsidianSettings(
        surfaceMode = enumOrDefault(prefs[Keys.SURFACE_MODE], SurfaceMode.AMOLED),
        glassIntensity = enumOrDefault(prefs[Keys.GLASS_INTENSITY], GlassIntensity.SUBTLE),
        accentPalette = enumOrDefault(prefs[Keys.ACCENT_PALETTE], AccentPalette.ICE_BLUE),
        digitScale = enumOrDefault(prefs[Keys.DIGIT_SCALE], DigitScale.STANDARD),
        avatarStyle = enumOrDefault(prefs[Keys.AVATAR_STYLE], AvatarStyle.CIRCLE),
        reducedTransparency = prefs[Keys.REDUCED_TRANSPARENCY] ?: false,
        reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
        startTab = enumOrDefault(prefs[Keys.START_TAB], StartTab.DIALER),
        hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
        confirmBeforeCall = prefs[Keys.CONFIRM_BEFORE_CALL] ?: false,
        t9Enabled = prefs[Keys.T9_ENABLED] ?: true,
        frequentContactsEnabled = prefs[Keys.FREQUENT_ENABLED] ?: true,
        postCallSummaryEnabled = prefs[Keys.POST_CALL_SUMMARY] ?: true,
        remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
      )
    }

  suspend fun getOnce(): ObsidianSettings = settingsFlow.first()

  suspend fun update(transform: (ObsidianSettings) -> ObsidianSettings) {
    context.obsidianPrefsDataStore.edit { prefs ->
      val current =
        ObsidianSettings(
          surfaceMode = enumOrDefault(prefs[Keys.SURFACE_MODE], SurfaceMode.AMOLED),
          glassIntensity = enumOrDefault(prefs[Keys.GLASS_INTENSITY], GlassIntensity.SUBTLE),
          accentPalette = enumOrDefault(prefs[Keys.ACCENT_PALETTE], AccentPalette.ICE_BLUE),
          digitScale = enumOrDefault(prefs[Keys.DIGIT_SCALE], DigitScale.STANDARD),
          avatarStyle = enumOrDefault(prefs[Keys.AVATAR_STYLE], AvatarStyle.CIRCLE),
          reducedTransparency = prefs[Keys.REDUCED_TRANSPARENCY] ?: false,
          reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
          startTab = enumOrDefault(prefs[Keys.START_TAB], StartTab.DIALER),
          hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
          confirmBeforeCall = prefs[Keys.CONFIRM_BEFORE_CALL] ?: false,
          t9Enabled = prefs[Keys.T9_ENABLED] ?: true,
          frequentContactsEnabled = prefs[Keys.FREQUENT_ENABLED] ?: true,
          postCallSummaryEnabled = prefs[Keys.POST_CALL_SUMMARY] ?: true,
          remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
        )
      val next = transform(current)
      prefs[Keys.SURFACE_MODE] = next.surfaceMode.name
      prefs[Keys.GLASS_INTENSITY] = next.glassIntensity.name
      prefs[Keys.ACCENT_PALETTE] = next.accentPalette.name
      prefs[Keys.DIGIT_SCALE] = next.digitScale.name
      prefs[Keys.AVATAR_STYLE] = next.avatarStyle.name
      prefs[Keys.REDUCED_TRANSPARENCY] = next.reducedTransparency
      prefs[Keys.REDUCED_MOTION] = next.reducedMotion
      prefs[Keys.START_TAB] = next.startTab.name
      prefs[Keys.HAPTICS_ENABLED] = next.hapticsEnabled
      prefs[Keys.CONFIRM_BEFORE_CALL] = next.confirmBeforeCall
      prefs[Keys.T9_ENABLED] = next.t9Enabled
      prefs[Keys.FREQUENT_ENABLED] = next.frequentContactsEnabled
      prefs[Keys.POST_CALL_SUMMARY] = next.postCallSummaryEnabled
      prefs[Keys.REMINDERS_ENABLED] = next.remindersEnabled
    }
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, fallback: T): T =
    if (value == null) fallback else runCatching { enumValueOf<T>(value) }.getOrDefault(fallback)
}
