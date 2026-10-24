package com.cinefiretv

import androidx.appcompat.app.AlertDialog
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import com.cinefiretv.sports.SportsConfig

/**
 * Device-local SportAPI.ai setup. The key is entered on the TV rather than placed in source,
 * a build command or the APK. Never render or log an already-saved key.
 */
internal fun MainActivity.showSportApiKeyDialog(onChanged: () -> Unit) {
    val edit = EditText(this).apply {
        hint = "sk_live_..."
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        setSingleLine(true)
        isFocusableInTouchMode = true
    }
    val pad = (24 * resources.displayMetrics.density).toInt()
    val holder = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(pad, 0, pad, 0)
        addView(edit)
    }
    val builder = AlertDialog.Builder(this)
        .setTitle(R.string.sports_settings_key_title)
        .setMessage(R.string.sports_settings_key_explanation)
        .setView(holder)
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(R.string.sports_settings_key_save, null)

    if (SportsConfig.hasDeviceSportApiKey(prefs)) {
        builder.setNeutralButton(R.string.sports_settings_key_remove) { _, _ ->
            SportsConfig.removeDeviceSportApiKey(prefs)
            onChanged()
        }
    }

    val dialog = builder.create()
    dialog.setOnShowListener {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setOnClickListener {
            val value = edit.text.toString().trim()
            if (!value.startsWith("sk_live_") || value.length < 20 || value.contains(' ')) {
                com.cinefiretv.ui.CINEFIRETVToast.makeText(this, R.string.sports_settings_key_invalid, Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            SportsConfig.saveDeviceSportApiKey(prefs, value)
            edit.text?.clear()
            dialog.dismiss()
            onChanged()
        }
    }
    dialog.show()
}
