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
import androidx.core.view.isVisible
import com.app.pillar.R
import com.app.pillar.data.scan_search.ScanParam
import com.app.pillar.util.ScanAttributes

class ScanDialog(private val context: Context) {

    interface OnDialogActionListener {
        fun onConfirmClicked(dataList: MutableList<ScanParam>)
        fun onCloseClicked()
        fun onRequireParameterError(errorCode: Int)
    }

    companion object {
        const val ERROR_CELL_ID_REQUIRED = 0
        const val ERROR_SECTOR_ID_E_NODE_B_REQUIRED = 1
        const val ERROR_CELL_ID_ARE_SAME = 2
        const val ERROR_SECTOR_ID_E_NODE_B_ARE_SAME = 3
    }

    private var dialog: AlertDialog? = null

    fun showDialog(listener: OnDialogActionListener?) {
        if (dialog?.isShowing == true) return

        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(context)
        val dialogView = inflater.inflate(R.layout.dialog_scan_detail, null)

        builder.setView(dialogView)

        // Icon
        val iconClose = dialogView.findViewById<ImageView>(R.id.icon_close)

        // Drop down
        val spinnerRat = dialogView.findViewById<Spinner>(R.id.spinner_rat)
        val spinnerOperator = dialogView.findViewById<Spinner>(R.id.spinner_operator)
        val spinnerCellInfo = dialogView.findViewById<Spinner>(R.id.spinner_cell_information)
        val spinnerRatSecond = dialogView.findViewById<Spinner>(R.id.spinner_rat_second)
        val spinnerOperatorSecond = dialogView.findViewById<Spinner>(R.id.spinner_operator_second)
        val spinnerCellInfoSecond = dialogView.findViewById<Spinner>(R.id.spinner_cell_information_second)

        // Input
        val editCellId = dialogView.findViewById<EditText>(R.id.edit_cell_id)
        val editENodeB = dialogView.findViewById<EditText>(R.id.edit_e_node_b)
        val editSectorId = dialogView.findViewById<EditText>(R.id.edit_sector_id)
        val editCellIdSecond = dialogView.findViewById<EditText>(R.id.edit_cell_id_second)
        val editENodeBSecond = dialogView.findViewById<EditText>(R.id.edit_e_node_b_second)
        val editSectorIdSecond = dialogView.findViewById<EditText>(R.id.edit_sector_id_second)

        // View
        val viewCellId = dialogView.findViewById<LinearLayout>(R.id.view_cell_id)
        val viewENodeBId = dialogView.findViewById<LinearLayout>(R.id.view_e_node_b)
        val viewSectorId = dialogView.findViewById<LinearLayout>(R.id.view_sector_id)
        val viewSecondMarkedCell = dialogView.findViewById<LinearLayout>(R.id.view_second_marked_cell)
        val viewCellIdSecond = dialogView.findViewById<LinearLayout>(R.id.view_cell_id_second)
        val viewENodeBIdSecond = dialogView.findViewById<LinearLayout>(R.id.view_e_node_b_second)
        val viewSectorIdSecond = dialogView.findViewById<LinearLayout>(R.id.view_sector_id_second)

        // Button
        val viewConfirm = dialogView.findViewById<FrameLayout>(R.id.view_confirm)
        val viewAddCell = dialogView.findViewById<FrameLayout>(R.id.view_add_cell)
        val viewRemoveCell = dialogView.findViewById<FrameLayout>(R.id.view_remove_cell)

        dialog = builder
            .setCancelable(false)
            .create()

        // Adapter
        val operatorAdapter = ScanAdapter(context, ScanAttributes.generateOperatorsName())
        val ratAdapter = ScanAdapter(context, ScanAttributes.generateRAT())
        val cellInfoAdapter = ScanAdapter(context, ScanAttributes.generateCellInformation())
        val operatorAdapterSecond = ScanAdapter(context, ScanAttributes.generateOperatorsName())
        val ratAdapterSecond = ScanAdapter(context, ScanAttributes.generateRAT())
        val cellInfoAdapterSecond = ScanAdapter(context, ScanAttributes.generateCellInformation())

        var selectedRat: String = ScanAttributes.generateRAT()[0]
        var selectedOperatorName: String = ScanAttributes.generateOperatorsName()[0]
        var selectedCellInfoIndex = 0
        var selectedRatSecond: String = ScanAttributes.generateRAT()[0]
        var selectedOperatorNameSecond: String = ScanAttributes.generateOperatorsName()[0]
        var selectedCellInfoIndexSecond = 0

        spinnerCellInfo.adapter = cellInfoAdapter
        spinnerCellInfo.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedCellInfoIndex = position

                if (selectedCellInfoIndex == 0) {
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

        spinnerCellInfoSecond.adapter = cellInfoAdapterSecond
        spinnerCellInfoSecond.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedCellInfoIndexSecond = position

                if (selectedCellInfoIndexSecond == 0) {
                    viewCellIdSecond.visibility = View.VISIBLE
                    viewENodeBIdSecond.visibility = View.GONE
                    viewSectorIdSecond.visibility = View.GONE
                } else {
                    viewCellIdSecond.visibility = View.GONE
                    viewENodeBIdSecond.visibility = View.VISIBLE
                    viewSectorIdSecond.visibility = View.VISIBLE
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

        spinnerOperatorSecond.adapter = operatorAdapterSecond
        spinnerOperatorSecond.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedOperatorNameSecond = ScanAttributes.generateOperatorsName()[position]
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

        spinnerRatSecond.adapter = ratAdapterSecond
        spinnerRatSecond.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                selectedRatSecond = ScanAttributes.generateRAT()[position]
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        iconClose.setOnClickListener {
            listener?.onCloseClicked()

            dialog?.dismiss()
            dialog = null
        }

        viewConfirm.setOnClickListener {
            val data = mutableListOf<ScanParam>()

            if (selectedCellInfoIndex == 0) {
                val cellId = editCellId.text.toString()

                if (cellId.isEmpty()) {
                    listener?.onRequireParameterError(ERROR_CELL_ID_REQUIRED)

                    dialog?.dismiss()
                    dialog = null

                    return@setOnClickListener
                } else {
                    data.add(ScanParam(
                        selectedRat,
                        selectedOperatorName,
                        cellId,
                        "",
                        ""
                    ))
                }
            } else {
                val sectorId = editSectorId.text.toString()
                val eNodeB = editENodeB.text.toString()

                if (sectorId.isEmpty() || eNodeB.isEmpty()) {
                    listener?.onRequireParameterError(ERROR_SECTOR_ID_E_NODE_B_REQUIRED)

                    dialog?.dismiss()
                    dialog = null

                    return@setOnClickListener
                } else {
                    data.add(ScanParam(
                        selectedRat,
                        selectedOperatorName,
                        "",
                        eNodeB,
                        sectorId
                    ))
                }
            }

            if (viewSecondMarkedCell.isVisible) {
                if (selectedCellInfoIndexSecond == 0) {
                    val cellId = editCellIdSecond.text.toString()

                    if (cellId.isEmpty()) {
                        listener?.onRequireParameterError(ERROR_CELL_ID_REQUIRED)

                        dialog?.dismiss()
                        dialog = null

                        return@setOnClickListener
                    } else {
                        if (data[0].cellId == null) {
                            data.add(ScanParam(
                                selectedRatSecond,
                                selectedOperatorNameSecond,
                                cellId,
                                "",
                                ""
                            ))
                        } else {
                            if (data[0].cellId == cellId) {
                                listener?.onRequireParameterError(ERROR_CELL_ID_ARE_SAME)

                                dialog?.dismiss()
                                dialog = null

                                return@setOnClickListener
                            } else {
                                data.add(ScanParam(
                                    selectedRatSecond,
                                    selectedOperatorNameSecond,
                                    cellId,
                                    "",
                                    ""
                                ))
                            }
                        }
                    }
                } else {
                    val sectorId = editSectorIdSecond.text.toString()
                    val eNodeB = editENodeBSecond.text.toString()

                    if (sectorId.isEmpty() || eNodeB.isEmpty()) {
                        listener?.onRequireParameterError(ERROR_SECTOR_ID_E_NODE_B_REQUIRED)

                        dialog?.dismiss()
                        dialog = null

                        return@setOnClickListener
                    } else {
                        if (data[0].eNodeB == null && data[0].sectorId == null) {
                            data.add(ScanParam(
                                selectedRatSecond,
                                selectedOperatorNameSecond,
                                "",
                                eNodeB,
                                sectorId
                            ))
                        } else {
                            if (data[0].eNodeB == eNodeB && data[0].sectorId == sectorId) {
                                listener?.onRequireParameterError(ERROR_SECTOR_ID_E_NODE_B_ARE_SAME)

                                dialog?.dismiss()
                                dialog = null

                                return@setOnClickListener
                            } else {
                                data.add(ScanParam(
                                    selectedRatSecond,
                                    selectedOperatorNameSecond,
                                    "",
                                    eNodeB,
                                    sectorId
                                ))
                            }
                        }
                    }
                }
            }

            listener?.onConfirmClicked(data)

            dialog?.dismiss()
            dialog = null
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

        dialog?.show()
    }

}