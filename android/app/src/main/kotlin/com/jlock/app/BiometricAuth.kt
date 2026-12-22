package com.jlock.app

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal

/**
 * Thin wrapper over the framework BiometricPrompt (no androidx dependency — keeps jLock light). Used for
 * the "Fingerprint" method only.
 *
 * jLock credentials are deliberately independent of the device's own screen lock, so the prompt allows
 * BIOMETRIC_STRONG **only** (no DEVICE_CREDENTIAL). The negative button ("Use another method") returns to
 * jLock's lock screen on the user's own PIN/pattern/password — never the device PIN.
 */
object BiometricAuth {
    private const val STRONG = BiometricManager.Authenticators.BIOMETRIC_STRONG

    /** How a prompt ended. */
    enum class Result {
        OK,
        OTHER_METHOD, // the user tapped "Use another method"
        CANCELLED,    // the user closed it, or it can't be used now (too many tries, no touch for a while)
        LOST,         // Android closed it, not the user: another screen came up over it, or the sensor was busy
    }

    /** A strong biometric (e.g. fingerprint) is enrolled and usable. */
    fun canFingerprint(c: Context): Boolean {
        val bm = c.getSystemService(BiometricManager::class.java) ?: return false
        return bm.canAuthenticate(STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Show the system fingerprint prompt; [negative] is the "Use another method" button. [onResult] fires once. A single
     * wrong finger keeps the prompt open. Must be called from an Activity. [onFailed] fires for each finger that isn't
     * recognised (for the log).
     */
    fun authenticate(
        activity: Context, title: String, subtitle: String, negative: String,
        onFailed: () -> Unit = {}, onResult: (Result) -> Unit,
    ) {
        var done = false
        fun finish(r: Result) { if (!done) { done = true; onResult(r) } }
        try {
            val prompt = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(STRONG)
                // Android reports this button only here (not as an error): without it the caller never hears back.
                .setNegativeButton(negative, activity.mainExecutor) { _, _ -> finish(Result.OTHER_METHOD) }
                .build()
            prompt.authenticate(CancellationSignal(), activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = finish(Result.OK)
                    override fun onAuthenticationFailed() {
                        try { onFailed() } catch (_: Throwable) {}
                    }
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = finish(
                        when (errorCode) {
                            BiometricPrompt.BIOMETRIC_ERROR_CANCELED, BiometricPrompt.BIOMETRIC_ERROR_HW_UNAVAILABLE,
                            BiometricPrompt.BIOMETRIC_ERROR_UNABLE_TO_PROCESS, BiometricPrompt.BIOMETRIC_ERROR_VENDOR -> Result.LOST
                            else -> Result.CANCELLED
                        }
                    )
                })
        } catch (_: Throwable) {
            finish(Result.CANCELLED)
        }
    }
}
