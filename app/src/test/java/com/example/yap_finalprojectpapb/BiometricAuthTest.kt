package com.example.yap_finalprojectpapb

import com.example.yap_finalprojectpapb.data.security.BiometricStatus
import com.example.yap_finalprojectpapb.domain.repository.BiometricStore
import com.example.yap_finalprojectpapb.domain.repository.StoredCredentials
import com.example.yap_finalprojectpapb.ui.viewmodels.AuthUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BiometricAuthTest {

    private class FakeBiometricStore : BiometricStore {
        private var quickLoginEnabled = false
        private var appLockEnabled = false
        private var credentials: StoredCredentials? = null

        override fun isQuickLoginEnabled(): Boolean = quickLoginEnabled
        override fun setQuickLoginEnabled(enabled: Boolean) {
            quickLoginEnabled = enabled
        }
        override fun isAppLockEnabled(): Boolean = appLockEnabled
        override fun setAppLockEnabled(enabled: Boolean) {
            appLockEnabled = enabled
        }
        override fun hasSavedCredentials(): Boolean = credentials != null
        override fun getSavedEmail(): String? = credentials?.email
        override fun saveCredentials(email: String, password: String) {
            credentials = StoredCredentials(email.trim(), password)
            quickLoginEnabled = true
        }
        override fun loadCredentials(): StoredCredentials? = credentials
        override fun clearCredentials() {
            credentials = null
            quickLoginEnabled = false
        }
        override fun clearAll() {
            clearCredentials()
            appLockEnabled = false
        }
    }

    @Test
    fun quickLoginEligibilityRequiresAllFlagsAndHardware() {
        val disabled = AuthUiState(
            biometricStatus = BiometricStatus.AVAILABLE,
            isQuickLoginEnabled = false,
            hasSavedBiometricCredentials = true
        )
        assertFalse(disabled.canUseBiometricQuickLogin)

        val noCreds = AuthUiState(
            biometricStatus = BiometricStatus.AVAILABLE,
            isQuickLoginEnabled = true,
            hasSavedBiometricCredentials = false
        )
        assertFalse(noCreds.canUseBiometricQuickLogin)

        val notEnrolled = AuthUiState(
            biometricStatus = BiometricStatus.NOT_ENROLLED,
            isQuickLoginEnabled = true,
            hasSavedBiometricCredentials = true
        )
        assertFalse(notEnrolled.canUseBiometricQuickLogin)

        val ready = AuthUiState(
            biometricStatus = BiometricStatus.AVAILABLE,
            isQuickLoginEnabled = true,
            hasSavedBiometricCredentials = true
        )
        assertTrue(ready.canUseBiometricQuickLogin)
    }

    @Test
    fun biometricStorePreservesAppLockAndClearsQuickLoginOnDisable() {
        val store = FakeBiometricStore()
        store.setAppLockEnabled(true)
        store.saveCredentials("willy@yap.app", "secret123")

        assertTrue(store.isAppLockEnabled())
        assertTrue(store.isQuickLoginEnabled())
        assertTrue(store.hasSavedCredentials())
        assertEquals("willy@yap.app", store.getSavedEmail())
        assertEquals(StoredCredentials("willy@yap.app", "secret123"), store.loadCredentials())

        store.clearCredentials()
        assertFalse(store.isQuickLoginEnabled())
        assertFalse(store.hasSavedCredentials())
        assertNull(store.loadCredentials())
        assertTrue(store.isAppLockEnabled())

        store.clearAll()
        assertFalse(store.isAppLockEnabled())
    }
}
