package com.lumora.util

import android.widget.ListView
import androidx.appcompat.app.AlertDialog

/** Shows a dialog made with setItems with the remote already on the first choice. Without this
 *  the focus lands on the button below the list, so OK would cancel instead of choosing. */
internal fun AlertDialog.Builder.showOnList(): AlertDialog = show().also { startOnFirstChoice(it.listView) }

internal fun android.app.AlertDialog.Builder.showOnList(): android.app.AlertDialog =
    show().also { startOnFirstChoice(it.listView) }

private fun startOnFirstChoice(list: ListView?) {
    list?.post {
        if (list.requestFocus() && list.selectedItemPosition < 0) list.setSelection(0)
    }
}
