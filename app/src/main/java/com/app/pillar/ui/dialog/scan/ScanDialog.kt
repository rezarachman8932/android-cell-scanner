package com.app.pillar.ui.dialog.scan

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.AdapterView
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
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
        val editCellId = dialogView.findViewById<EditText>(R.id.edit_cell_id)
        val editENodeB = dialogView.findViewById<EditText>(R.id.edit_e_node_b)
        val editSectorId = dialogView.findViewById<EditText>(R.id.edit_sector_id)
        val viewSkip = dialogView.findViewById<FrameLayout>(R.id.view_skip)
        val viewConfirm = dialogView.findViewById<FrameLayout>(R.id.view_confirm)

        val dialog = builder.create()

        val operatorAdapter = ScanAdapter(context, ScanAttributes.generateOperatorsName())
        val ratAdapter = ScanAdapter(context, ScanAttributes.generateRAT())

        var selectedRat: String? = null
        var selectedOperatorName: String? = null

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

        dialog.show()
    }

}