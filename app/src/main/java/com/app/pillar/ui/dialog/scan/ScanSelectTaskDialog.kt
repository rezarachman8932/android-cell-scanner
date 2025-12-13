package com.app.pillar.ui.dialog.scan

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.AdapterView
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import com.app.pillar.R
import com.app.pillar.data.scan_search.ScanGetTaskParam

class ScanSelectTaskDialog(private val context: Context) {

    interface OnSelectTaskActionListener {
        fun onConfirmClicked(data: ScanGetTaskParam)
        fun onCloseClicked()
    }

    fun showDialog(assignedTaskList: MutableList<ScanGetTaskParam>, listener: OnSelectTaskActionListener?) {
        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(context)
        val dialogView = inflater.inflate(R.layout.dialog_select_task, null)

        builder.setView(dialogView)

        val iconClose = dialogView.findViewById<ImageView>(R.id.icon_close)
        val viewButtonConfirm = dialogView.findViewById<FrameLayout>(R.id.view_confirm_assigned_task)
        val spinnerAssignedTask = dialogView.findViewById<Spinner>(R.id.spinner_assigned_task)
        val textSelectedMarkedCells = dialogView.findViewById<TextView>(R.id.text_selected_marked_cells)

        val dialog = builder
            .setCancelable(false)
            .create()

        var selectedTaskIndex: Int = -1

        if (assignedTaskList.isNotEmpty()) {
            val taskNames = assignedTaskList.map { it.name }
            val taskAdapter = ScanAdapter(context, taskNames)

            selectedTaskIndex = 0

            val builder = StringBuilder()
            for (info in assignedTaskList[0].cellSites) {
                builder.append("${info.rat} - ${info.operatorName}\n")
                builder.append("Marked Cell: ${info.eci}\n")
                builder.append("\n")
            }
            textSelectedMarkedCells.text = builder.toString().trim()

            spinnerAssignedTask.adapter = taskAdapter
            spinnerAssignedTask.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                    selectedTaskIndex = position
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
        } else {
            viewButtonConfirm.isEnabled = false
        }

        iconClose.setOnClickListener {
            listener?.onCloseClicked()
            dialog.dismiss()
        }

        viewButtonConfirm.setOnClickListener {
            listener?.onConfirmClicked(assignedTaskList[selectedTaskIndex])
            dialog.dismiss()
        }

        dialog.show()
    }

}