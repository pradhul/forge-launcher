package com.pradhul.forge.greyscale

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast

/** Android entry points for :app. The module does not import launcher classes. */
object GreyscaleEntry {
    fun status(context: Context): GreyscaleLogic.Status {
        return GreyscaleLogic.status(GreyscaleController.snapshot(context))
    }

    fun launch(context: Context) {
        if (Build.VERSION.SDK_INT < Greyscale.MIN_SDK) {
            Toast.makeText(context, R.string.greyscale_unsupported, Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(context, GreyscaleActivity::class.java)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
        if (context is Activity) {
            context.startActivity(intent)
            context.overridePendingTransition(0, 0)
        } else {
            context.startActivity(intent)
        }
    }
}
