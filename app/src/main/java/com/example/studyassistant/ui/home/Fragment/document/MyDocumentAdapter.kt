package com.example.studyassistant.ui.home.Fragment.document

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.studyassistant.databinding.ItemMyDocumentBinding

class MyDocumentAdapter : RecyclerView.Adapter<MyDocumentAdapter.MyDocumentViewHolder>() {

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
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class MyDocumentViewHolder(
        private val binding: ItemMyDocumentBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: MyDocumentItem) {
            binding.tvItemTitle.text = item.title
            binding.tvItemSubtitle.text = item.subtitle
            binding.tvItemPercent.text = "${item.progressPercent}%"
            binding.tvItemTime.text = item.timeAgo
        }
    }
}
