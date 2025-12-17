package com.app.pillar.ui.dialog.confirmation

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import com.app.pillar.R
import com.app.pillar.data.confirmation.ConfirmationDialogParam

class ConfirmationDialog(private val context: Context) {

    interface OnConfirmationActionListener {
        fun onConfirmClicked()
        fun onCancelClicked()
    }

    private var dialog: AlertDialog? = null

    fun showDialog(dataConfirmation: ConfirmationDialogParam, listener: OnConfirmationActionListener?) {
        if (dialog?.isShowing == true) return

        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(context)
        val dialogView = inflater.inflate(R.layout.dialog_confirmation, null)

        builder.setView(dialogView)

        val textTitle = dialogView.findViewById<TextView>(R.id.text_confirmation_title)
        val textDesc = dialogView.findViewById<TextView>(R.id.text_confirmation_desc)
        val buttonPositiveLabel = dialogView.findViewById<TextView>(R.id.text_confirmation_button_positive)
        val iconPositiveLabel = dialogView.findViewById<ImageView>(R.id.icon_confirmation_button_positive)
        val buttonNegative = dialogView.findViewById<FrameLayout>(R.id.view_button_negative)
        val buttonPositive = dialogView.findViewById<FrameLayout>(R.id.view_button_positive)

        dialog = builder
            .setCancelable(false)
            .create()

        textTitle.text = dataConfirmation.title
        textDesc.text = dataConfirmation.description
        buttonPositiveLabel.text = dataConfirmation.positiveButtonLabel
        iconPositiveLabel.setImageResource(dataConfirmation.positiveButtonIcon)

        buttonNegative.setOnClickListener {
            listener?.onCancelClicked()

            dialog?.dismiss()
            dialog = null
        }

        buttonPositive.setOnClickListener {
            listener?.onConfirmClicked()

            dialog?.dismiss()
            dialog = null
        }

        dialog?.show()
    }

}