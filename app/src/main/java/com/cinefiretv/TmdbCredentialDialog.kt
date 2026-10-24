package com.cinefiretv

import androidx.appcompat.app.AlertDialog
import android.content.Context
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast

/** User-supplied TMDB v3 key, saved on this device. Never display an existing credential. */
internal fun MainActivity.showTmdbKeyDialog(onSaved: () -> Unit) {
    val entry = EditText(this).apply {
        hint = "Chave API TMDB v3 (32 caracteres)"
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        setSingleLine(true)
        isFocusableInTouchMode = true
    }
    val padding = (24 * resources.displayMetrics.density).toInt()
    val layout = LinearLayout(this).apply {
        setPadding(padding, 0, padding, 0)
        addView(entry)
    }
    val dialog = AlertDialog.Builder(this)
        .setTitle("Configurar TMDB para Descobrir")
        .setMessage("Cole sua chave API v3 do TMDB. Ela fica salva neste aplicativo e não será apagada nas atualizações.")
        .setView(layout)
        .setNegativeButton("Depois", null)
        .setPositiveButton("Salvar chave", null)
        .create()
    dialog.setOnShowListener {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setOnClickListener {
            val key = entry.text.toString().trim()
            if (!key.matches(Regex("[a-fA-F0-9]{32}"))) {
                com.cinefiretv.ui.CINEFIRETVToast.makeText(this, "Use a chave API v3 de 32 caracteres.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            getSharedPreferences("cinefiretv_scraper_prefs", Context.MODE_PRIVATE)
                .edit().putString("tmdb_api_key", key).apply()
            entry.text?.clear()
            dialog.dismiss()
            onSaved()
        }
    }
    dialog.show()
}
