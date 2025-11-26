package com.app.pillar.ui.dialog.scan

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.AdapterView
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import com.app.pillar.R
import com.app.pillar.data.scan_search.ScanParam
import com.app.pillar.util.ScanAttributes

class ScanDialog(private val context: Context) {

    interface OnDialogActionListener {
        fun onConfirmClicked(dataList: MutableList<ScanParam>)
        fun onCloseClicked()
        fun onSkipClicked()
    }

    fun showDialog(listener: OnDialogActionListener?) {
        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(context)
        val dialogView = inflater.inflate(R.layout.dialog_scan_detail, null)

        builder.setView(dialogView)

        val iconClose = dialogView.findViewById<ImageView>(R.id.icon_close)

        val spinnerRat = dialogView.findViewById<Spinner>(R.id.spinner_rat)
        val spinnerOperator = dialogView.findViewById<Spinner>(R.id.spinner_operator)
        val spinnerCellInfo = dialogView.findViewById<Spinner>(R.id.spinner_cell_information)

        val editCellId = dialogView.findViewById<EditText>(R.id.edit_cell_id)
        val editENodeB = dialogView.findViewById<EditText>(R.id.edit_e_node_b)
        val editSectorId = dialogView.findViewById<EditText>(R.id.edit_sector_id)

        val viewCellId = dialogView.findViewById<LinearLayout>(R.id.view_cell_id)
        val viewENodeBId = dialogView.findViewById<LinearLayout>(R.id.view_e_node_b)
        val viewSectorId = dialogView.findViewById<LinearLayout>(R.id.view_sector_id)
        val viewSkip = dialogView.findViewById<FrameLayout>(R.id.view_skip)
        val viewConfirm = dialogView.findViewById<FrameLayout>(R.id.view_confirm)
        val viewAddCell = dialogView.findViewById<FrameLayout>(R.id.view_add_cell)
        val viewRemoveCell = dialogView.findViewById<FrameLayout>(R.id.view_remove_cell)
        val viewSecondMarkedCell = dialogView.findViewById<LinearLayout>(R.id.view_second_marked_cell)

        val dialog = builder.create()

        val operatorAdapter = ScanAdapter(context, ScanAttributes.generateOperatorsName())
        val ratAdapter = ScanAdapter(context, ScanAttributes.generateRAT())
        val cellInfoAdapter = ScanAdapter(context, ScanAttributes.generateCellInformation())

        var selectedRat: String = ScanAttributes.generateRAT()[0]
        var selectedOperatorName: String = ScanAttributes.generateOperatorsName()[0]
        var selectedCellInfo1: String = ScanAttributes.generateCellInformation()[0]

        spinnerCellInfo.adapter = cellInfoAdapter
        spinnerCellInfo.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedCellInfo1 = ScanAttributes.generateCellInformation()[position]

                if (position == 0) {
                    viewCellId.visibility = View.VISIBLE
                    viewENodeBId.visibility = View.GONE
                    viewSectorId.visibility = View.GONE
                } else {
                    viewCellId.visibility = View.GONE
                    viewENodeBId.visibility = View.VISIBLE
                    viewSectorId.visibility = View.VISIBLE
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        spinnerOperator.adapter = operatorAdapter
        spinnerOperator.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedOperatorName = ScanAttributes.generateOperatorsName()[position]
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        spinnerRat.adapter = ratAdapter
        spinnerRat.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedRat = ScanAttributes.generateRAT()[position]
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        iconClose.setOnClickListener {
            listener?.onCloseClicked()
            dialog.dismiss()
        }

        viewSkip.setOnClickListener {
            listener?.onSkipClicked()
            dialog.dismiss()
        }

        viewConfirm.setOnClickListener {
            val data = mutableListOf<ScanParam>()
            data.add(ScanParam(
                selectedRat,
                selectedOperatorName,
                editCellId.text.toString(),
                editENodeB.text.toString(),
                editSectorId.text.toString()
            ))
            listener?.onConfirmClicked(data)
            dialog.dismiss()
        }

        viewAddCell.setOnClickListener {
            viewSecondMarkedCell.visibility = View.VISIBLE
            viewAddCell.visibility = View.GONE
            viewRemoveCell.visibility = View.VISIBLE
        }

        viewRemoveCell.setOnClickListener {
            viewSecondMarkedCell.visibility = View.GONE
            viewAddCell.visibility = View.VISIBLE
            viewRemoveCell.visibility = View.GONE
        }

        dialog.show()
    }

}