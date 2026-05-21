package com.example.studyassistant.ui.home.Fragment.document

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.studyassistant.R
import com.example.studyassistant.databinding.ItemMyDocumentBinding

class MyDocumentAdapter(
    private val onItemClick: (MyDocumentItem) -> Unit = {},
    private val onDeleteClick: (MyDocumentItem) -> Unit = {},
) : RecyclerView.Adapter<MyDocumentAdapter.MyDocumentViewHolder>() {

    private val items = mutableListOf<MyDocumentItem>()
    private var expandedReadId: String? = null

    fun submitItems(newItems: List<MyDocumentItem>) {
        items.clear()
        items.addAll(newItems)
        if (expandedReadId !in newItems.map { it.readId }) {
            expandedReadId = null
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MyDocumentViewHolder {
        val binding = ItemMyDocumentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MyDocumentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MyDocumentViewHolder, position: Int) {
        holder.bind(items[position], onItemClick, onDeleteClick)
    }

    override fun getItemCount(): Int = items.size

    inner class MyDocumentViewHolder(
        private val binding: ItemMyDocumentBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(
            item: MyDocumentItem,
            onItemClick: (MyDocumentItem) -> Unit,
            onDeleteClick: (MyDocumentItem) -> Unit,
        ) = with(binding) {
            val expanded = item.readId == expandedReadId

            binding.tvItemTitle.text = item.title
            binding.tvItemTime.text = item.timeAgo
            actionGroup.visibility = if (expanded) View.VISIBLE else View.GONE
            btnMore.setImageResource(
                if (expanded) R.drawable.ic_plan_close else R.drawable.ic_plan_more_vertical
            )

            cardItem.setOnClickListener {
                onItemClick(item)
            }
            btnMore.setOnClickListener {
                val oldExpandedId = expandedReadId
                expandedReadId = if (expanded) null else item.readId
                notifyDocumentChanged(oldExpandedId)
                notifyDocumentChanged(item.readId)
            }
            btnDeleteDocument.setOnClickListener {
                expandedReadId = null
                notifyDocumentChanged(item.readId)
                onDeleteClick(item)
            }
        }
    }

    private fun notifyDocumentChanged(readId: String?) {
        if (readId.isNullOrBlank()) return
        val index = items.indexOfFirst { it.readId == readId }
        if (index >= 0) notifyItemChanged(index)
    }
}
