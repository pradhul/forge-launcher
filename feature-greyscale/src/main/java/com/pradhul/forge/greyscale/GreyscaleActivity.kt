package com.pradhul.forge.greyscale

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

/**
 * Invisible launcher entry for Pixel Quick Tap. Toggles greyscale and finishes
 * without joining the home task or recents.
 */
class GreyscaleActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overridePendingTransition(0, 0)
        when (GreyscaleController.toggle(this)) {
            GreyscaleLogic.Action.TurnOn -> toast(R.string.greyscale_toast_on)
            GreyscaleLogic.Action.TurnOff -> toast(R.string.greyscale_toast_off)
            GreyscaleLogic.Action.NeedsAccess -> {
                toast(R.string.greyscale_need_access)
                runCatching { startActivity(GreyscaleController.accessSettingsIntent(this)) }
            }
            GreyscaleLogic.Action.Unsupported -> toast(R.string.greyscale_unsupported)
        }
        finish()
        overridePendingTransition(0, 0)
    }

    private fun toast(res: Int) {
        Toast.makeText(applicationContext, res, Toast.LENGTH_SHORT).show()
    }
}
