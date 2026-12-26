package com.nkapps.nkmuzik.player

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.fragment.app.FragmentActivity
import androidx.mediarouter.app.MediaRouteChooserDialogFragment
import androidx.mediarouter.media.MediaControlIntent
import androidx.mediarouter.media.MediaRouteSelector

object CastManager {
    fun showCastDialog(context: Context) {
        // 1. Primary: Open Android's native Cast / Wireless Display / Smart View screen (FOSS-friendly & works with TVs/Miracast/Chromecast)
        try {
            val castSettingsIntent = Intent(Settings.ACTION_CAST_SETTINGS).apply {
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            if (castSettingsIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(castSettingsIntent)
                return
            }
        } catch (_: Exception) {
            // Fall through to MediaRouteChooserDialog
        }

        // 2. Fallback: AndroidX MediaRouteChooserDialog for audio/Bluetooth route selection
        val selector = MediaRouteSelector.Builder()
            .addControlCategory(MediaControlIntent.CATEGORY_LIVE_AUDIO)
            .addControlCategory(MediaControlIntent.CATEGORY_LIVE_VIDEO)
            .addControlCategory(MediaControlIntent.CATEGORY_REMOTE_PLAYBACK)
            .build()

        val activity = context.findActivity()
        if (activity is FragmentActivity) {
            try {
                val dialogFragment = MediaRouteChooserDialogFragment()
                dialogFragment.routeSelector = selector
                dialogFragment.show(activity.supportFragmentManager, "mediaRouteChooserDialogFragment")
            } catch (_: Exception) {
                try {
                    val dialog = androidx.mediarouter.app.MediaRouteChooserDialog(activity)
                    dialog.routeSelector = selector
                    dialog.show()
                } catch (ex: Exception) {
                    ex.printStackTrace()
                }
            }
        } else {
            try {
                val dialog = androidx.mediarouter.app.MediaRouteChooserDialog(context)
                dialog.routeSelector = selector
                dialog.show()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

private tailrec fun Context.findActivity(): FragmentActivity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is FragmentActivity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
