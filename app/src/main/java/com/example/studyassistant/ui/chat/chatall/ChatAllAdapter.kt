package com.example.studyassistant.ui.chat.chatall

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.studyassistant.R
import com.example.studyassistant.databinding.ItemChatAllBinding

class ChatAllAdapter(
    private val onItemClick: (ChatAllItem) -> Unit = {},
    private val onDeleteClick: (ChatAllItem) -> Unit = {},
) : RecyclerView.Adapter<ChatAllAdapter.ChatAllViewHolder>() {

    private val items = mutableListOf<ChatAllItem>()
    private var expandedSessionId: String? = null

    fun submitItems(newItems: List<ChatAllItem>) {
        items.clear()
        items.addAll(newItems)
        if (expandedSessionId !in newItems.map { it.sessionId }) {
            expandedSessionId = null
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatAllViewHolder {
        val binding = ItemChatAllBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return ChatAllViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ChatAllViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ChatAllViewHolder(
        private val binding: ItemChatAllBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ChatAllItem) = with(binding) {
            val expanded = item.sessionId == expandedSessionId

            tvItemTitle.text = item.title
            tvItemTime.text = item.timeLabel
            actionGroup.visibility = if (expanded) View.VISIBLE else View.GONE
            btnMore.setImageResource(
                if (expanded) R.drawable.ic_plan_close else R.drawable.ic_plan_more_vertical,
            )

            cardItem.setOnClickListener {
                onItemClick(item)
            }
            btnMore.setOnClickListener {
                val oldExpandedId = expandedSessionId
                expandedSessionId = if (expanded) null else item.sessionId
                notifyChatChanged(oldExpandedId)
                notifyChatChanged(item.sessionId)
            }
            btnDeleteChat.setOnClickListener {
                expandedSessionId = null
                notifyChatChanged(item.sessionId)
                onDeleteClick(item)
            }
        }
    }

    private fun notifyChatChanged(sessionId: String?) {
        if (sessionId.isNullOrBlank()) return
        val index = items.indexOfFirst { it.sessionId == sessionId }
        if (index >= 0) notifyItemChanged(index)
    }
}
