package com.app.pillar.ui.dialog.scan

import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.app.pillar.R
import com.app.pillar.data.scan_search.ScanGetTaskParam
import com.app.pillar.ext.createDivider
import com.app.pillar.ext.dpToPx

class ScanNewTaskDialog(private val context: Context) {

    interface OnNewTaskActionListener {
        fun onAcknowledgeClicked()
    }

    private var dialog: AlertDialog? = null

    fun showDialog(data: MutableList<ScanGetTaskParam>, listener: OnNewTaskActionListener?) {
        if (dialog?.isShowing == true) return

        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(context)
        val dialogView = inflater.inflate(R.layout.dialog_new_scan_task, null)

        builder.setView(dialogView)

        val layoutScanTasks = dialogView.findViewById<LinearLayout>(R.id.layout_scan_tasks)
        val viewButtonAcknowledge = dialogView.findViewById<FrameLayout>(R.id.view_button_acknowledge)

        dialog = builder
            .setCancelable(false)
            .create()

        data.forEachIndexed { index, task ->
            val textScanTaskName = TextView(context).apply {
                text = task.name
                textSize = 16f
                setTextColor(context.getColor(R.color.white))
                setTypeface(null, Typeface.BOLD)
            }

            val builder = StringBuilder()
            for (info in task.cellSites) {
                builder.append("${info.rat} - ${info.operatorName}\n")
                builder.append("Marked Cell: ${info.eci}\n")
                builder.append("\n")
            }

            val textScanTaskCells = TextView(context).apply {
                text = builder.toString().trim()
                textSize = 14f
                setTextColor(context.getColor(R.color.white))

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = 4.dpToPx(context)
                }
            }

            layoutScanTasks.addView(textScanTaskName)
            layoutScanTasks.addView(textScanTaskCells)

            if (index != data.lastIndex) {
                layoutScanTasks.addView(createDivider(context))
            }
        }

        viewButtonAcknowledge.setOnClickListener {
            listener?.onAcknowledgeClicked()

            dialog?.dismiss()
            dialog = null
        }

        dialog?.show()
    }

}