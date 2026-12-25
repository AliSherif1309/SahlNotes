package com.sahl.notes.security

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.sahl.notes.R

/**
 * Biometric & Device Credential (PIN / Pattern / Password) vault helper for locked SahlNotes.
 * Handles API 26-29 vs API 30+ BiometricPrompt authenticator combinations safely without crashing.
 */
object BiometricVault {

    private fun allowedAuthenticators(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Authenticators.BIOMETRIC_STRONG or Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL
        } else {
            Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL
        }

    fun isDeviceSecurityAvailable(context: Context): Boolean {
        val bm = BiometricManager.from(context)
        val status = runCatching { bm.canAuthenticate(allowedAuthenticators()) }.getOrDefault(
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE
        )
        if (status == BiometricManager.BIOMETRIC_SUCCESS) return true
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return km?.isDeviceSecure == true
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = activity.getString(R.string.vault_prompt_title),
        subtitle: String = activity.getString(R.string.vault_prompt_subtitle),
        onSuccess: () -> Unit,
        onError: (String?) -> Unit = {}
    ) {
        if (!isDeviceSecurityAvailable(activity)) {
            onError(activity.getString(R.string.vault_no_device_security))
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val userCancelled = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    onError(if (userCancelled) null else errString.toString())
                }
            }
        )

        val promptInfo = runCatching {
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(allowedAuthenticators())
                .build()
        }.getOrElse {
            // Safe fallback for any OEM quirk on legacy API 26-28
            @Suppress("DEPRECATION")
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setDeviceCredentialAllowed(true)
                .build()
        }

        runCatching { prompt.authenticate(promptInfo) }
            .onFailure { onError(activity.getString(R.string.vault_auth_failed)) }
    }
}
