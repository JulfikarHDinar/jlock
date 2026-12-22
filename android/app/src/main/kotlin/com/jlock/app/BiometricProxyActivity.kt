package com.jlock.app

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Choreographer

/**
 * A no-UI Activity whose only job is to host the system BiometricPrompt over a locked app. The lock overlay sits
 * above the prompt, so this screen first covers the app in the lock's own colors, then tells the overlay to step
 * aside ([covering]) and raises the prompt — the app is never shown. Delivers the result to [pending] exactly
 * once and finishes; only a prompt lost to another screen leaves it waiting, for the next try to bring it back.
 *
 * Each launch carries a number ([gen]); a screen whose number is no longer the overlay's (the overlay gave up on it,
 * or started another) closes without prompting or reporting, so a stale one can never hold up the next try.
 */
class BiometricProxyActivity : Activity() {
    companion object {
        /** The try the overlay is waiting for; bumped by the overlay to drop one. */
        @Volatile
        var gen = 0

        /** Set by the overlay just before launch; invoked once with the result, then cleared. */
        @Volatile
        var pending: ((BiometricAuth.Result) -> Unit)? = null

        /** Set by the overlay; called once this screen covers the app. */
        @Volatile
        var covering: (() -> Unit)? = null

        /** Set by the overlay; called when something comes up over this screen while its prompt is open. */
        @Volatile
        var uncovered: (() -> Unit)? = null

        /** True once this screen has stopped (the user left: HOME, Recents, screen off), so a cancel then must
         *  not put the lock back up over whatever they went to. Still false while a system prompt is over it. */
        @Volatile
        var stopped = false

        private var current: java.lang.ref.WeakReference<BiometricProxyActivity>? = null

        /** This screen is the one in front. */
        val inFront get() = current?.get()?.resumed == true

        /** Close the prompt screen if one is open (its try was dropped or is no longer wanted). */
        fun cancel() { current?.get()?.let { if (!it.isFinishing) it.finish() } }
    }

    private var myGen = -1
    private var delivered = false
    private var started = false
    private var resumed = false

    private val live get() = myGen == gen && !isFinishing

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(LockColors.from(this).bg))
        myGen = intent.getIntExtra("gen", -1)
        stopped = false
        current = java.lang.ref.WeakReference(this)
    }

    /** The next try, with this screen still there from the last one (under the app, or waiting): brought back rather than
     *  closed and opened again, because a closing screen put the app in front for a moment, and Android then closed the
     *  new prompt too. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        myGen = intent.getIntExtra("gen", -1)
        started = false
        delivered = false
    }

    override fun onStart() {
        super.onStart()
        stopped = false
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        if (!live || delivered) { finish(); return } // delivered: whatever was over it closed, and no new try came
        // Don't wait for window focus: the lock window above holds input focus, so this screen may never get it
        // while the lock is up (the prompt then stayed hidden under the lock). Once this screen has drawn — it now
        // covers the app — take the lock down and raise the prompt.
        window.decorView.post { Choreographer.getInstance().postFrameCallback { begin() } }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) begin()
    }

    override fun onPause() {
        resumed = false
        // Don't wait for Android to close the prompt: the app's own next screen would show until then.
        if (started && !delivered && live) uncovered?.invoke()
        super.onPause()
    }

    override fun onStop() {
        if (!isFinishing) stopped = true
        super.onStop()
    }

    private fun begin() {
        if (started || !live) return
        started = true
        covering?.invoke()
        covering = null
        val label = intent.getStringExtra("label") ?: "this app"
        val pkg = intent.getStringExtra("pkg") ?: ""
        val g = myGen
        BiometricAuth.authenticate(this, "Unlock $label", "Use your fingerprint", "Use another method",
            onFailed = { LockStore.logEvent(this, LockStore.LOG_FAIL, pkg) }) { if (g == myGen) deliver(it) }
    }

    private fun deliver(result: BiometricAuth.Result) {
        if (delivered) return
        delivered = true
        // Android reports "cancelled by the user" also when another screen came up over this one and it closed the
        // prompt for that. The user can only cancel it while this screen is in front.
        val r = if (result == BiometricAuth.Result.CANCELLED && !resumed) BiometricAuth.Result.LOST else result
        val mine = myGen == gen
        if (mine) {
            val cb = pending
            pending = null
            cb?.invoke(r)
        }
        if (mine && r == BiometricAuth.Result.LOST) return // the lock opens it again, or closes this screen as it goes
        finish()
        overridePendingTransition(0, 0)
    }

    override fun onDestroy() {
        // Android closes the system prompt itself once this screen is gone (also cancelling it here crashed System UI
        // on Android 13 when both happened at once). Safety net: leaving without a result reports it lost, so the
        // overlay never hangs.
        deliver(BiometricAuth.Result.LOST)
        super.onDestroy()
    }
}
