package com.example.studyassistant.ui.home.Fragment.document

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.studyassistant.databinding.ItemMyDocumentBinding

class MyDocumentAdapter(
    private val onItemClick: (MyDocumentItem) -> Unit = {},
    private val onDeleteClick: (MyDocumentItem) -> Unit = {},
) : RecyclerView.Adapter<MyDocumentAdapter.MyDocumentViewHolder>() {

    private val items = mutableListOf<MyDocumentItem>()

    fun submitItems(newItems: List<MyDocumentItem>) {
        items.clear()
        items.addAll(newItems)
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

    class MyDocumentViewHolder(
        private val binding: ItemMyDocumentBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(
            item: MyDocumentItem,
            onItemClick: (MyDocumentItem) -> Unit,
            onDeleteClick: (MyDocumentItem) -> Unit,
        ) {
            binding.tvItemTitle.text = item.title
            binding.tvItemTime.text = item.timeAgo
            binding.actionGroup.visibility = View.GONE
            binding.cardItem.setOnClickListener {
                onItemClick(item)
            }
            binding.btnMore.setOnClickListener {
                binding.actionGroup.visibility = if (binding.actionGroup.visibility == View.VISIBLE) {
                    View.GONE
                } else {
                    View.VISIBLE
                }
            }
            binding.btnDeleteDocument.setOnClickListener {
                binding.actionGroup.visibility = View.GONE
                onDeleteClick(item)
            }
        }
    }
}
