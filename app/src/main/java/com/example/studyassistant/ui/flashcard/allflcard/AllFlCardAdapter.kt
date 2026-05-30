package com.example.studyassistant.ui.flashcard.allflcard

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.studyassistant.R
import com.example.studyassistant.databinding.ItemRecentBinding
import kotlin.math.roundToInt

class AllFlCardAdapter(
    private val onItemClick: (AllFlCardItem) -> Unit = {},
    private val onDeleteClick: (AllFlCardItem) -> Unit = {},
) : RecyclerView.Adapter<AllFlCardAdapter.AllFlCardViewHolder>() {

    private val items = mutableListOf<AllFlCardItem>()
    private var expandedFlashcardId: String? = null

    fun submitItems(newItems: List<AllFlCardItem>) {
        items.clear()
        items.addAll(newItems)
        if (expandedFlashcardId !in newItems.map { it.flashcardId }) {
            expandedFlashcardId = null
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AllFlCardViewHolder {
        val binding = ItemRecentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return AllFlCardViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AllFlCardViewHolder, position: Int) {
        holder.bind(items[position], onItemClick, onDeleteClick)
    }

    override fun getItemCount(): Int = items.size

    inner class AllFlCardViewHolder(
        private val binding: ItemRecentBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(
            item: AllFlCardItem,
            onItemClick: (AllFlCardItem) -> Unit,
            onDeleteClick: (AllFlCardItem) -> Unit,
        ) = with(binding) {
            val expanded = item.flashcardId == expandedFlashcardId

            tvItemTitle.text = item.title
            tvType.text = item.typeLabel
            tvItemTime.text = item.timeLabel
            imgDone.setImageResource(R.drawable.ic_flashcard)

            actionGroup.visibility = if (expanded) View.VISIBLE else View.GONE
            btnMore.setImageResource(
                if (expanded) R.drawable.ic_plan_close else R.drawable.ic_plan_more_vertical
            )

            cardItem.setOnClickListener { onItemClick(item) }
            btnMore.setOnClickListener {
                val oldExpandedId = expandedFlashcardId
                expandedFlashcardId = if (expanded) null else item.flashcardId
                notifyFlashcardChanged(oldExpandedId)
                notifyFlashcardChanged(item.flashcardId)
            }
            btnDeleteDocument.setOnClickListener {
                expandedFlashcardId = null
                notifyFlashcardChanged(item.flashcardId)
                onDeleteClick(item)
            }
        }
    }

    private fun notifyFlashcardChanged(flashcardId: String?) {
        if (flashcardId.isNullOrBlank()) return
        val index = items.indexOfFirst { it.flashcardId == flashcardId }
        if (index >= 0) notifyItemChanged(index)
    }
}
