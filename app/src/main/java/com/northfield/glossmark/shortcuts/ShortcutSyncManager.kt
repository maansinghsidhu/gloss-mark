package com.northfield.glossmark.shortcuts

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.northfield.glossmark.MainActivity
import com.northfield.glossmark.R

object LaunchActions {
    const val ACTION_NEW_SEDAN = "com.northfield.glossmark.ACTION_NEW_SEDAN"
    const val ACTION_QUICK_DEPTH = "com.northfield.glossmark.ACTION_QUICK_DEPTH"
    const val ACTION_LAST_QUOTE = "com.northfield.glossmark.ACTION_LAST_QUOTE"
    const val ACTION_CAMERA_INSPECT = "com.northfield.glossmark.ACTION_CAMERA_INSPECT"
    const val EXTRA_INSPECTION_ID = "extra_inspection_id"
    const val EXTRA_TORCH_ON = "extra_torch_on"
}

object ShortcutSyncManager {
    fun updateLastOpenQuoteShortcut(
        context: Context,
        inspectionId: String,
        vehicleTitle: String,
    ) {
        runCatching {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = LaunchActions.ACTION_LAST_QUOTE
                putExtra(LaunchActions.EXTRA_INSPECTION_ID, inspectionId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val label = vehicleTitle.take(24).ifBlank { "Last Open Quote" }
            val shortcut = ShortcutInfoCompat.Builder(context, "dynamic_last_quote")
                .setShortLabel(label)
                .setLongLabel("Resume $label")
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_quote))
                .setIntent(intent)
                .build()
            ShortcutManagerCompat.pushDynamicShortcut(context, shortcut)
        }
    }
}
