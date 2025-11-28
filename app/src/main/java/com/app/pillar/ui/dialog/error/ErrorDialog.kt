package com.app.pillar.ui.dialog.error

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.FrameLayout
import com.app.pillar.R

class ErrorDialog(private val context: Context) {

    interface OnErrorActionListener {
        fun onButtonClicked()
    }

    fun showDialog(listener: OnErrorActionListener?) {
        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(context)
        val dialogView = inflater.inflate(R.layout.dialog_error_operator, null)

        builder.setView(dialogView)

        val button = dialogView.findViewById<FrameLayout>(R.id.view_change_detail_scan)
        val dialog = builder
            .setCancelable(false)
            .create()

        button.setOnClickListener {
            listener?.onButtonClicked()
            dialog.dismiss()
        }

        dialog.show()
    }

}