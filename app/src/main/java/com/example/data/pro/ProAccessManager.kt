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
    val isSupporterUnlocked: Boolean = false,
    val isDebugOverrideActive: Boolean = false,
    val isDebugBuild: Boolean = false,
    val weeklyScansUsed: Int = 0,
    val weeklyScansLimit: Int = ProAccessManager.FREE_WEEKLY_PHOTO_SCAN_LIMIT
) {
    val isPro: Boolean
        get() = isSupporterUnlocked || (isDebugBuild && isDebugOverrideActive)

    val remainingFreePhotoScans: Int
        get() = (weeklyScansLimit - weeklyScansUsed).coerceAtLeast(0)
}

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
        get() = _state.value.isPro

    fun requestProPrompt(reason: ProFeatureReason) {
        _promptReason.value = reason
    }

    fun dismissProPrompt() {
        _promptReason.value = null
    }

    fun refresh() {
        _state.value = buildState()
    }

    fun canCreatePetProfile(existingCount: Int): Boolean =
        isPro || existingCount < FREE_PET_LIMIT

    fun canAddHealthEntry(existingCount: Int): Boolean =
        isPro || existingCount < FREE_HEALTH_ENTRY_LIMIT

    fun canSaveBehaviorScan(existingCount: Int): Boolean =
        isPro || existingCount < FREE_SCAN_HISTORY_LIMIT

    fun canRunPhotoScan(): Boolean {
        refresh()
        return _state.value.isPro || _state.value.weeklyScansUsed < FREE_WEEKLY_PHOTO_SCAN_LIMIT
    }

    fun recordPhotoScanIfFree() {
        val current = buildState()
        if (!current.isPro) {
            store.incrementWeeklyScanCount()
        }
        _state.value = buildState()
    }

    fun canExportPdf(): Boolean = isPro

    fun canUseJsonBackup(): Boolean = isPro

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
        val weeklyUsed = store.getCurrentWeeklyScanCount()
        val debugOverride = isDebugBuild && store.isDebugOverrideEnabled

        return ProAccessState(
            isSupporterUnlocked = store.isSupporterUnlocked,
            isDebugOverrideActive = debugOverride,
            isDebugBuild = isDebugBuild,
            weeklyScansUsed = weeklyUsed,
            weeklyScansLimit = FREE_WEEKLY_PHOTO_SCAN_LIMIT
        )
    }

    companion object {
        const val FREE_PET_LIMIT = 1
        const val FREE_HEALTH_ENTRY_LIMIT = 5
        const val FREE_SCAN_HISTORY_LIMIT = 5
        const val FREE_WEEKLY_PHOTO_SCAN_LIMIT = 3
    }
}
