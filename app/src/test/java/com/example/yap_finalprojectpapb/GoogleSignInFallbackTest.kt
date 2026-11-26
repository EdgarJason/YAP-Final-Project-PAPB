package com.example.yap_finalprojectpapb

import com.example.yap_finalprojectpapb.data.repository.shouldFallbackToGoogleWebFlow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleSignInFallbackTest {

    @Test
    fun credentialManagerConfigurationAndSha1ErrorsTriggerWebFallback() {
        assertTrue(shouldFallbackToGoogleWebFlow("[16] Account reauth failed."))
        assertTrue(shouldFallbackToGoogleWebFlow("[28444] Developer console is not set up correctly."))
        assertTrue(
            shouldFallbackToGoogleWebFlow(
                "During begin sign in, failure response from one tap: 16: Cannot find a matching credential."
            )
        )
        assertTrue(shouldFallbackToGoogleWebFlow(null))
    }

    @Test
    fun explicitUserCancellationDoesNotTriggerWebFallback() {
        assertFalse(shouldFallbackToGoogleWebFlow("User cancelled the selector"))
        assertFalse(shouldFallbackToGoogleWebFlow("android.credentials.GetCredentialException.TYPE_USER_CANCELED"))
    }
}
