package com.app.pillar.ui.dialog.confirmation

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.FrameLayout
import com.app.pillar.R

class ConfirmationDialog(private val context: Context) {

    interface OnConfirmationActionListener {
        fun onConfirmClicked()
        fun onCancelClicked()
    }

    fun showDialog(listener: OnConfirmationActionListener?) {
        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(context)
        val dialogView = inflater.inflate(R.layout.dialog_stop_scan, null)

        builder.setView(dialogView)

        val buttonCancel = dialogView.findViewById<FrameLayout>(R.id.view_cancel_scan)
        val buttonConfirm = dialogView.findViewById<FrameLayout>(R.id.view_confirm_stop_scan)

        val dialog = builder
            .setCancelable(false)
            .create()

        buttonCancel.setOnClickListener {
            listener?.onCancelClicked()
            dialog.dismiss()
        }

        buttonConfirm.setOnClickListener {
            listener?.onConfirmClicked()
            dialog.dismiss()
        }

        dialog.show()
    }

}