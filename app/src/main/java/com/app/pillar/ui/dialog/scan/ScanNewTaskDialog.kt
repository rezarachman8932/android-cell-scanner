package com.app.pillar.ui.dialog.scan

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.TextView
import com.app.pillar.R
import com.app.pillar.data.scan_search.ScanGetTaskParam
import com.app.pillar.helper.SimInfoHelper

class ScanNewTaskDialog(private val context: Context) {

    interface OnNewTaskActionListener {
        fun onAcknowledgeClicked()
    }

    private var dialog: AlertDialog? = null

    fun showDialog(data: ScanGetTaskParam, listener: OnNewTaskActionListener?) {
        if (dialog?.isShowing == true) return

        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(context)
        val dialogView = inflater.inflate(R.layout.dialog_new_scan_task, null)

        builder.setView(dialogView)

        val textScanTaskName = dialogView.findViewById<TextView>(R.id.text_scan_task_name)
        val textScanTaskCellSites = dialogView.findViewById<TextView>(R.id.text_scan_task_cell_sites)
        val viewButtonAcknowledge = dialogView.findViewById<FrameLayout>(R.id.view_button_acknowledge)

        dialog = builder
            .setCancelable(false)
            .create()

        textScanTaskName.text = data.name
        textScanTaskCellSites.text = SimInfoHelper.generateTaskDetail(data.cellSites)

        viewButtonAcknowledge.setOnClickListener {
            listener?.onAcknowledgeClicked()

            dialog?.dismiss()
            dialog = null
        }

        dialog?.show()
    }

}