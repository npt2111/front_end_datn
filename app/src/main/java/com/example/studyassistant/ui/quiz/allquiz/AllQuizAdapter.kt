package com.example.studyassistant.ui.quiz.allquiz

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.studyassistant.R
import com.example.studyassistant.databinding.ItemRecentBinding
import kotlin.math.roundToInt

class AllQuizAdapter(
    private val onItemClick: (AllQuizItem) -> Unit = {},
    private val onDeleteClick: (AllQuizItem) -> Unit = {},
) : RecyclerView.Adapter<AllQuizAdapter.AllQuizViewHolder>() {

    private val items = mutableListOf<AllQuizItem>()
    private var expandedQuizId: String? = null

    fun submitItems(newItems: List<AllQuizItem>) {
        items.clear()
        items.addAll(newItems)
        if (expandedQuizId !in newItems.map { it.quizId }) {
            expandedQuizId = null
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AllQuizViewHolder {
        val binding = ItemRecentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return AllQuizViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AllQuizViewHolder, position: Int) {
        holder.bind(items[position], onItemClick, onDeleteClick)
    }

    override fun getItemCount(): Int = items.size

    inner class AllQuizViewHolder(
        private val binding: ItemRecentBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(
            item: AllQuizItem,
            onItemClick: (AllQuizItem) -> Unit,
            onDeleteClick: (AllQuizItem) -> Unit,
        ) = with(binding) {
            val expanded = item.quizId == expandedQuizId

            tvItemTitle.text = item.title
            tvType.text = item.typeLabel
            tvItemTime.text = item.timeLabel
            imgDone.setImageResource(R.drawable.ic_quiz)

            actionGroup.visibility = if (expanded) View.VISIBLE else View.GONE
            btnMore.setImageResource(
                if (expanded) R.drawable.ic_plan_close else R.drawable.ic_plan_more_vertical
            )

            cardItem.setOnClickListener { onItemClick(item) }
            btnMore.setOnClickListener {
                val oldExpandedId = expandedQuizId
                expandedQuizId = if (expanded) null else item.quizId
                notifyQuizChanged(oldExpandedId)
                notifyQuizChanged(item.quizId)
            }
            btnDeleteDocument.setOnClickListener {
                expandedQuizId = null
                notifyQuizChanged(item.quizId)
                onDeleteClick(item)
            }
        }
    }

    private fun notifyQuizChanged(quizId: String?) {
        if (quizId.isNullOrBlank()) return
        val index = items.indexOfFirst { it.quizId == quizId }
        if (index >= 0) notifyItemChanged(index)
    }
}
