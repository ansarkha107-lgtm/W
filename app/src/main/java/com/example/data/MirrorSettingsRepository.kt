package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.geometry.LineStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mirrorPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mirror_pool_prefs"
)

enum class TableSizeProfile(val label: String, val ballRadius: Double) {
    COMPACT_7FT("7ft", 14.0),
    STANDARD_8FT("8ft", 12.5),
    PRO_9FT("9ft", 11.2),
}

data class MirrorDisplayPrefs(
    val showMirrorTable: Boolean = true,
    val showDiamondLabels: Boolean = true,
    val verticalTableInPortrait: Boolean = true,
    val lineStyle: LineStyle = LineStyle.SOLID,
    val lineThicknessDp: Float = 2.4f,
    val aimRange: Float = 900f,
    val showLinesAlways: Boolean = true,
    val showAimWheel: Boolean = true,
    val showAimOverlay: Boolean = true,
    val overlayOpacity: Float = 0.84f,
    val phoneScaleFactor: Float = 1.0f,
    val tableProfile: TableSizeProfile = TableSizeProfile.STANDARD_8FT,
)

class MirrorSettingsRepository(private val context: Context) {

    private object Keys {
        val SHOW_MIRROR_TABLE = booleanPreferencesKey("show_mirror_table")
        val SHOW_DIAMOND_LABELS = booleanPreferencesKey("show_diamond_labels")
        val VERTICAL_TABLE_PORTRAIT = booleanPreferencesKey("vertical_table_portrait")
        val LINE_STYLE = stringPreferencesKey("line_style")
        val LINE_THICKNESS = floatPreferencesKey("line_thickness")
        val AIM_RANGE = floatPreferencesKey("aim_range")
        val SHOW_LINES_ALWAYS = booleanPreferencesKey("show_lines_always")
        val SHOW_AIM_WHEEL = booleanPreferencesKey("show_aim_wheel")
        val SHOW_AIM_OVERLAY = booleanPreferencesKey("show_aim_overlay")
        val OVERLAY_OPACITY = floatPreferencesKey("overlay_opacity")
        val PHONE_SCALE_FACTOR = floatPreferencesKey("phone_scale_factor")
        val TABLE_PROFILE = stringPreferencesKey("table_profile")
    }

    val prefsFlow: Flow<MirrorDisplayPrefs> = context.mirrorPrefsDataStore.data.map { prefs ->
        val styleName = prefs[Keys.LINE_STYLE] ?: LineStyle.SOLID.name
        val style = LineStyle.entries.firstOrNull { it.name == styleName } ?: LineStyle.SOLID
        val profileName = prefs[Keys.TABLE_PROFILE] ?: TableSizeProfile.STANDARD_8FT.name
        val profile = TableSizeProfile.entries.firstOrNull { it.name == profileName }
            ?: TableSizeProfile.STANDARD_8FT
        MirrorDisplayPrefs(
            showMirrorTable = prefs[Keys.SHOW_MIRROR_TABLE] ?: true,
            showDiamondLabels = prefs[Keys.SHOW_DIAMOND_LABELS] ?: true,
            verticalTableInPortrait = prefs[Keys.VERTICAL_TABLE_PORTRAIT] ?: true,
            lineStyle = style,
            lineThicknessDp = prefs[Keys.LINE_THICKNESS] ?: 2.4f,
            aimRange = prefs[Keys.AIM_RANGE] ?: 900f,
            showLinesAlways = prefs[Keys.SHOW_LINES_ALWAYS] ?: true,
            showAimWheel = prefs[Keys.SHOW_AIM_WHEEL] ?: true,
            showAimOverlay = prefs[Keys.SHOW_AIM_OVERLAY] ?: true,
            overlayOpacity = prefs[Keys.OVERLAY_OPACITY] ?: 0.84f,
            phoneScaleFactor = prefs[Keys.PHONE_SCALE_FACTOR] ?: 1.0f,
            tableProfile = profile,
        )
    }

    suspend fun setShowMirrorTable(enabled: Boolean) {
        context.mirrorPrefsDataStore.edit { it[Keys.SHOW_MIRROR_TABLE] = enabled }
    }

    suspend fun setShowDiamondLabels(enabled: Boolean) {
        context.mirrorPrefsDataStore.edit { it[Keys.SHOW_DIAMOND_LABELS] = enabled }
    }

    suspend fun setVerticalTableInPortrait(enabled: Boolean) {
        context.mirrorPrefsDataStore.edit { it[Keys.VERTICAL_TABLE_PORTRAIT] = enabled }
    }

    suspend fun setLineStyle(style: LineStyle) {
        context.mirrorPrefsDataStore.edit { it[Keys.LINE_STYLE] = style.name }
    }

    suspend fun setLineThickness(thickness: Float) {
        context.mirrorPrefsDataStore.edit { it[Keys.LINE_THICKNESS] = thickness }
    }

    suspend fun setAimRange(range: Float) {
        context.mirrorPrefsDataStore.edit { it[Keys.AIM_RANGE] = range }
    }

    suspend fun setShowLinesAlways(enabled: Boolean) {
        context.mirrorPrefsDataStore.edit { it[Keys.SHOW_LINES_ALWAYS] = enabled }
    }

    suspend fun setShowAimWheel(enabled: Boolean) {
        context.mirrorPrefsDataStore.edit { it[Keys.SHOW_AIM_WHEEL] = enabled }
    }

    suspend fun setShowAimOverlay(enabled: Boolean) {
        context.mirrorPrefsDataStore.edit { it[Keys.SHOW_AIM_OVERLAY] = enabled }
    }

    suspend fun setOverlayOpacity(opacity: Float) {
        context.mirrorPrefsDataStore.edit { it[Keys.OVERLAY_OPACITY] = opacity.coerceIn(0.45f, 0.98f) }
    }

    suspend fun setPhoneScaleFactor(scale: Float) {
        context.mirrorPrefsDataStore.edit { it[Keys.PHONE_SCALE_FACTOR] = scale.coerceIn(0.8f, 1.15f) }
    }

    suspend fun setTableProfile(profile: TableSizeProfile) {
        context.mirrorPrefsDataStore.edit { it[Keys.TABLE_PROFILE] = profile.name }
    }
}
