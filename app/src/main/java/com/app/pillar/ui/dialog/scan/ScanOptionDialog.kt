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

    fun showDialog(listener: OnOptionActionListener?) {
        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(context)
        val dialogView = inflater.inflate(R.layout.dialog_scan_option, null)

        builder.setView(dialogView)

        val viewSelectTask = dialogView.findViewById<FrameLayout>(R.id.view_select_task)
        val viewMarkManually = dialogView.findViewById<FrameLayout>(R.id.view_mark_manually)
        val viewScanWithoutMarking = dialogView.findViewById<FrameLayout>(R.id.view_scan_without_marking)
        val iconClose = dialogView.findViewById<ImageView>(R.id.icon_close)

        val dialog = builder
            .setCancelable(false)
            .create()

        viewSelectTask.setOnClickListener {
            listener?.onSelectTaskClicked()
            dialog.dismiss()
        }

        viewMarkManually.setOnClickListener {
            listener?.onMarkManuallyClicked()
            dialog.dismiss()
        }

        viewScanWithoutMarking.setOnClickListener {
            listener?.onScanWithoutMarkingClicked()
            dialog.dismiss()
        }

        iconClose.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

}