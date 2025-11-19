package com.app.pillar.ui.dialog.scan

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.app.pillar.R

class ScanAdapter(
    context: Context,
    private val items: List<String>
) : ArrayAdapter<String>(context, 0, items) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.view_spinner, parent, false)

        val text = view.findViewById<TextView>(R.id.text_spinner_item)
        val icon = view.findViewById<ImageView>(R.id.icon_chevron)

        text.text = items[position]
        icon.setOnClickListener {
            val current = icon.drawable
            val iconChevronDown = ContextCompat.getDrawable(context, R.drawable.ic_chevron_down)

            if (current.constantState == iconChevronDown?.constantState) {
                icon.setImageResource(R.drawable.ic_chevron_up)
            } else {
                icon.setImageResource(R.drawable.ic_chevron_down)
            }
        }

        return view
    }

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.view_spinner_drop_down, parent, false)

        val text = view.findViewById<TextView>(R.id.text_spinner_drop_down)
        text.text = items[position]

        return view
    }

}