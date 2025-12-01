package com.app.pillar.ui.view.session

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.app.pillar.R
import com.app.pillar.domain.model.scan.SessionItem

class SessionListAdapter(
    private var items: List<SessionItem>
) : RecyclerView.Adapter<SessionListAdapter.SessionViewHolder>() {

    inner class SessionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvSession: TextView = itemView.findViewById(R.id.text_session_id)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_session, parent, false)
        return SessionViewHolder(view)
    }

    override fun onBindViewHolder(holder: SessionViewHolder, position: Int) {
        val item = items[position]
        holder.tvSession.text = item.sessionId
    }

    override fun getItemCount(): Int = items.size

//    fun update(newItems: List<SessionItem>) {
//        items = newItems
//        notifyDataSetChanged()
//    }

}