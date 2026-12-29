package com.example.data.privacy

import android.content.Context

data class VetContact(
    val clinicName: String = "",
    val phoneNumber: String = "",
    val emergencyNote: String = ""
) {
    val hasAnyInfo: Boolean
        get() = clinicName.isNotBlank() || phoneNumber.isNotBlank() || emergencyNote.isNotBlank()
}

class VetContactStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun load(): VetContact {
        return VetContact(
            clinicName = preferences.getString(KEY_CLINIC_NAME, "").orEmpty(),
            phoneNumber = preferences.getString(KEY_PHONE_NUMBER, "").orEmpty(),
            emergencyNote = preferences.getString(KEY_EMERGENCY_NOTE, "").orEmpty()
        )
    }

    fun save(contact: VetContact) {
        preferences.edit()
            .putString(KEY_CLINIC_NAME, contact.clinicName.trim().take(120))
            .putString(KEY_PHONE_NUMBER, sanitizePhone(contact.phoneNumber))
            .putString(KEY_EMERGENCY_NOTE, contact.emergencyNote.trim().take(300))
            .apply()
    }

    fun clear() {
        preferences.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "pawlens_vet_contact"
        private const val KEY_CLINIC_NAME = "clinic_name"
        private const val KEY_PHONE_NUMBER = "phone_number"
        private const val KEY_EMERGENCY_NOTE = "emergency_note"

        internal fun sanitizePhone(raw: String): String {
            val primary = raw.split(';', '\n', ',')
                .map { it.trim() }
                .firstOrNull { candidate -> candidate.count { it.isDigit() } >= 3 }
                ?: raw
            return primary.filter { it.isDigit() || it in charArrayOf('+', ' ', '-', '(', ')', '/') }
                .trim()
                .take(40)
        }
    }
}
