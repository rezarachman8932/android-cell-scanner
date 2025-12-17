package com.app.pillar.ui.dialog.scan

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.ImageView
import com.app.pillar.R

class ScanOptionDialog(private val context: Context) {

    interface OnOptionActionListener {
        fun onSelectTaskClicked()
        fun onMarkManuallyClicked()
        fun onScanWithoutMarkingClicked()
    }

    private var dialog: AlertDialog? = null

    fun showDialog(listener: OnOptionActionListener?) {
        if (dialog?.isShowing == true) return

        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(context)
        val dialogView = inflater.inflate(R.layout.dialog_scan_option, null)

        builder.setView(dialogView)

        val viewSelectTask = dialogView.findViewById<FrameLayout>(R.id.view_select_task)
        val viewMarkManually = dialogView.findViewById<FrameLayout>(R.id.view_mark_manually)
        val viewScanWithoutMarking = dialogView.findViewById<FrameLayout>(R.id.view_scan_without_marking)
        val iconClose = dialogView.findViewById<ImageView>(R.id.icon_close)

        dialog = builder
            .setCancelable(false)
            .create()

        viewSelectTask.setOnClickListener {
            listener?.onSelectTaskClicked()

            dialog?.dismiss()
            dialog = null
        }

        viewMarkManually.setOnClickListener {
            listener?.onMarkManuallyClicked()

            dialog?.dismiss()
            dialog = null
        }

        viewScanWithoutMarking.setOnClickListener {
            listener?.onScanWithoutMarkingClicked()

            dialog?.dismiss()
            dialog = null
        }

        iconClose.setOnClickListener {
            dialog?.dismiss()
            dialog = null
        }

        dialog?.show()
    }

}