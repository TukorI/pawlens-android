package com.example.data.pro

import android.content.Context
import com.example.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ProFeatureReason {
    UNLIMITED_PETS,
    UNLIMITED_HEALTH_ENTRIES,
    UNLIMITED_SCAN_HISTORY,
    UNLIMITED_PHOTO_SCANS,
    PDF_EXPORT,
    JSON_BACKUP,
    WEIGHT_CHART_AND_REMINDERS,
    GENERAL
}

data class ProAccessState(
    val isSupporterUnlocked: Boolean = true,
    val isDebugOverrideActive: Boolean = false,
    val isDebugBuild: Boolean = false,
    val weeklyScansUsed: Int = 0,
    val weeklyScansLimit: Int = ProAccessManager.FREE_WEEKLY_PHOTO_SCAN_LIMIT
) {
    val isPro: Boolean
        get() = true

    val remainingFreePhotoScans: Int
        get() = Int.MAX_VALUE
}

/**
 * All PawLens features are freely unlocked without limits (F-Droid & IzzyOnDroid FOSS policy).
 * Support via Buy Me a Coffee is strictly voluntary.
 */
class ProAccessManager(
    context: Context,
    private val isDebugBuild: Boolean = BuildConfig.DEBUG,
    private val store: ProPreferencesStore = ProPreferencesStore(context)
) {
    private val _state = MutableStateFlow(buildState())
    val state: StateFlow<ProAccessState> = _state.asStateFlow()

    private val _promptReason = MutableStateFlow<ProFeatureReason?>(null)
    val promptReason: StateFlow<ProFeatureReason?> = _promptReason.asStateFlow()

    val isPro: Boolean
        get() = true

    fun requestProPrompt(reason: ProFeatureReason) {
        // Intentionally no-op: all features are unlocked for everyone.
        _promptReason.value = null
    }

    fun dismissProPrompt() {
        _promptReason.value = null
    }

    fun refresh() {
        _state.value = buildState()
    }

    fun canCreatePetProfile(existingCount: Int): Boolean = true

    fun canAddHealthEntry(existingCount: Int): Boolean = true

    fun canSaveBehaviorScan(existingCount: Int): Boolean = true

    fun canRunPhotoScan(): Boolean = true

    fun recordPhotoScanIfFree() {
        // Intentionally no-op: no scan quotas.
    }

    fun canExportPdf(): Boolean = true

    fun canUseJsonBackup(): Boolean = true

    fun unlockAsSupporter() {
        store.isSupporterUnlocked = true
        _state.value = buildState()
    }

    fun lockSupporterPro() {
        store.isSupporterUnlocked = false
        _state.value = buildState()
    }

    fun setDebugProEnabled(enabled: Boolean) {
        if (!isDebugBuild) return
        store.isDebugOverrideEnabled = enabled
        _state.value = buildState()
    }

    fun resetWeeklyScanQuota() {
        store.resetWeeklyScanCount()
        _state.value = buildState()
    }

    fun clearAll() {
        store.clearAll()
        _state.value = buildState()
    }

    private fun buildState(): ProAccessState {
        return ProAccessState(
            isSupporterUnlocked = true,
            isDebugOverrideActive = false,
            isDebugBuild = isDebugBuild,
            weeklyScansUsed = 0,
            weeklyScansLimit = FREE_WEEKLY_PHOTO_SCAN_LIMIT
        )
    }

    companion object {
        const val FREE_PET_LIMIT = Int.MAX_VALUE
        const val FREE_HEALTH_ENTRY_LIMIT = Int.MAX_VALUE
        const val FREE_SCAN_HISTORY_LIMIT = Int.MAX_VALUE
        const val FREE_WEEKLY_PHOTO_SCAN_LIMIT = Int.MAX_VALUE
    }
}
