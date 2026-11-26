package com.example.yap_finalprojectpapb.domain.repository

data class StoredCredentials(
    val email: String,
    val password: String
)

interface BiometricStore {
    fun isQuickLoginEnabled(): Boolean
    fun setQuickLoginEnabled(enabled: Boolean)
    fun isAppLockEnabled(): Boolean
    fun setAppLockEnabled(enabled: Boolean)
    fun hasSavedCredentials(): Boolean
    fun getSavedEmail(): String?
    fun saveCredentials(email: String, password: String)
    fun loadCredentials(): StoredCredentials?
    fun clearCredentials()
    fun clearAll()
}
