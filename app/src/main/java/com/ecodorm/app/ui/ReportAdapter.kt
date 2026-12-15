package com.ecodorm.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ecodorm.app.R
import com.ecodorm.app.model.ReportItem

class ReportAdapter(
    private val showReporter: Boolean,
    private val onClick: ((ReportItem) -> Unit)? = null
) : ListAdapter<ReportItem, ReportAdapter.ReportViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReportViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_report, parent, false)
        return ReportViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReportViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ReportViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvIssueType: TextView = itemView.findViewById(R.id.tvItemIssueType)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvItemStatus)
        private val tvLocation: TextView = itemView.findViewById(R.id.tvItemLocation)
        private val layoutDateTime: View = itemView.findViewById(R.id.layoutItemDateTime)
        private val tvDateTime: TextView = itemView.findViewById(R.id.tvItemDateTime)
        private val tvDescription: TextView = itemView.findViewById(R.id.tvItemDescription)
        private val layoutReporter: View = itemView.findViewById(R.id.layoutItemReporter)
        private val action: TextView = itemView.findViewById(R.id.tvItemAction)
        private val tvReporter: TextView = itemView.findViewById(R.id.tvItemReporter)

        fun bind(item: ReportItem) {
            tvIssueType.text = item.issueType.ifBlank { "Energy Report" }
            action.text = item.actionHint
            action.visibility = if (item.actionHint.isEmpty()) View.GONE else View.VISIBLE
            tvStatus.bindStatusPill(item.status)
            tvLocation.text = item.location.ifBlank { "Unspecified location" }

            val dateTimeLabel = listOf(item.date, item.time)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (dateTimeLabel.isNotEmpty()) {
                tvDateTime.text = dateTimeLabel
                layoutDateTime.visibility = View.VISIBLE
            } else {
                layoutDateTime.visibility = View.GONE
            }

            if (item.description.isNotBlank()) {
                tvDescription.text = item.description
                tvDescription.visibility = View.VISIBLE
            } else {
                tvDescription.visibility = View.GONE
            }

            if (showReporter && item.userEmail.isNotBlank()) {
                tvReporter.text = item.userEmail
                layoutReporter.visibility = View.VISIBLE
            } else {
                layoutReporter.visibility = View.GONE
            }

            if (onClick != null) {
                itemView.isClickable = true
                itemView.isFocusable = true
                itemView.setOnClickListener { onClick.invoke(item) }
            } else {
                itemView.isClickable = false
                itemView.isFocusable = false
                itemView.setOnClickListener(null)
            }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<ReportItem>() {
        override fun areItemsTheSame(oldItem: ReportItem, newItem: ReportItem): Boolean =
            oldItem.documentId == newItem.documentId

        override fun areContentsTheSame(oldItem: ReportItem, newItem: ReportItem): Boolean =
            oldItem == newItem
    }
}
