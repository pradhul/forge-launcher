package com.pradhul.forge.greyscale

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

/**
 * Invisible launcher entry for Pixel Quick Tap. Toggles greyscale and finishes
 * without joining the home task or recents.
 *
 * singleInstance + onNewIntent: a second Quick Tap must run the toggle again
 * even if this instance is still around (for example right after opening
 * Modes access). noHistory / finishOnTaskLaunch / own taskAffinity keep a
 * leftover settings page from becoming the next Quick Tap target.
 */
class GreyscaleActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overridePendingTransition(0, 0)
        runToggle()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        overridePendingTransition(0, 0)
        runToggle()
    }

    private fun runToggle() {
        val action = GreyscaleController.toggle(this)
        when (action) {
            GreyscaleLogic.Action.TurnOn -> toast(R.string.greyscale_toast_on)
            GreyscaleLogic.Action.TurnOff -> toast(R.string.greyscale_toast_off)
            GreyscaleLogic.Action.NeedsAccess -> toast(R.string.greyscale_need_access)
            GreyscaleLogic.Action.Failed -> toast(R.string.greyscale_failed)
            GreyscaleLogic.Action.Unsupported -> toast(R.string.greyscale_unsupported)
        }
        if (GreyscaleLogic.shouldOpenAccessSettings(action)) {
            runCatching { startActivity(GreyscaleController.accessSettingsIntent(this)) }
        }
        finish()
        overridePendingTransition(0, 0)
    }

    private fun toast(res: Int) {
        Toast.makeText(applicationContext, res, Toast.LENGTH_SHORT).show()
    }
}
