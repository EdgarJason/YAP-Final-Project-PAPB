package com.example.yap_finalprojectpapb.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yap_finalprojectpapb.data.security.BiometricPromptHelper
import com.example.yap_finalprojectpapb.ui.components.AppButton
import com.example.yap_finalprojectpapb.ui.components.AppButtonColorStyle
import com.example.yap_finalprojectpapb.ui.components.AppButtonVariant
import com.example.yap_finalprojectpapb.ui.components.YapMascot
import com.example.yap_finalprojectpapb.ui.theme.BlueDarker
import com.example.yap_finalprojectpapb.ui.theme.BlueNormal
import com.example.yap_finalprojectpapb.ui.theme.Neutral500
import com.example.yap_finalprojectpapb.ui.theme.NeutralWhite
import com.example.yap_finalprojectpapb.ui.theme.PlusJakartaSansFamily
import com.example.yap_finalprojectpapb.ui.theme.RedLight
import com.example.yap_finalprojectpapb.ui.theme.RedNormal
import com.example.yap_finalprojectpapb.ui.theme.YAPFinalProjectPAPBTheme

@Composable
fun BiometricLockScreen(
    userEmail: String,
    errorMessage: String?,
    onUnlockSuccess: () -> Unit,
    onBiometricError: (String) -> Unit,
    onSwitchAccountClick: () -> Unit
) {
    val context = LocalContext.current
    val triggerPrompt = {
        BiometricPromptHelper.authenticate(
            context = context,
            title = "Buka Kunci YAP AI Builder",
            subtitle = "Verifikasi sidik jari untuk melanjutkan",
            negativeButtonText = "Batal",
            onSuccess = onUnlockSuccess,
            onError = onBiometricError
        )
    }

    LaunchedEffect(Unit) {
        triggerPrompt()
    }

    BiometricLockContent(
        userEmail = userEmail,
        errorMessage = errorMessage,
        onUnlockClick = triggerPrompt,
        onSwitchAccountClick = onSwitchAccountClick
    )
}

@Composable
private fun BiometricLockContent(
    userEmail: String,
    errorMessage: String?,
    onUnlockClick: () -> Unit,
    onSwitchAccountClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = NeutralWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                YapMascot(
                    size = 120.dp,
                    showSpeechBubble = false
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Aplikasi Terkunci",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = BlueDarker
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (userEmail.isNotBlank()) {
                        "Gunakan sidik jari untuk membuka akun $userEmail"
                    } else {
                        "Verifikasi sidik jari untuk melanjutkan"
                    },
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    color = Neutral500,
                    textAlign = TextAlign.Center
                )

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Surface(
                        color = RedLight,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = RedNormal,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 48.dp)
            ) {
                AppButton(
                    text = "Buka dengan Sidik Jari",
                    onClick = onUnlockClick,
                    variant = AppButtonVariant.Primary,
                    colorStyle = AppButtonColorStyle.Blue,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = "Sidik Jari",
                            tint = NeutralWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                AppButton(
                    text = "Ganti Akun / Logout",
                    onClick = onSwitchAccountClick,
                    variant = AppButtonVariant.Secondary,
                    colorStyle = AppButtonColorStyle.Blue
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun BiometricLockScreenPreview() {
    YAPFinalProjectPAPBTheme {
        BiometricLockContent(
            userEmail = "user@yap.app",
            errorMessage = null,
            onUnlockClick = {},
            onSwitchAccountClick = {}
        )
    }
}
