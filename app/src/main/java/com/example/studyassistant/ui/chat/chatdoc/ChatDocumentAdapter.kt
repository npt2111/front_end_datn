package com.example.studyassistant.ui.chat.chatdoc

import android.animation.ObjectAnimator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.recyclerview.widget.RecyclerView
import com.example.studyassistant.data.ChatDocumentMessage
import com.example.studyassistant.databinding.ItemChatDocumentMessageBinding
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class ChatDocumentAdapter : RecyclerView.Adapter<ChatDocumentAdapter.ChatMessageViewHolder>() {

    private val items = mutableListOf<ChatDocumentMessage>()

    fun submitItems(newItems: List<ChatDocumentMessage>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatMessageViewHolder {
        val binding = ItemChatDocumentMessageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return ChatMessageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ChatMessageViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun onViewRecycled(holder: ChatMessageViewHolder) {
        holder.stopTypingAnimation()
        super.onViewRecycled(holder)
    }

    override fun getItemCount(): Int = items.size

    class ChatMessageViewHolder(
        private val binding: ItemChatDocumentMessageBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        private var dotAnimations: List<ObjectAnimator> = emptyList()

        fun bind(item: ChatDocumentMessage) = with(binding) {
            stopTypingAnimation()
            val isTyping = item.role == "typing"
            val isUser = item.role == "user"
            val isAssistant = item.role == "assistant"

            aiAvatar.visibility = if (isAssistant || isTyping) View.VISIBLE else View.GONE
            tvAssistantMessage.visibility = if (isAssistant) View.VISIBLE else View.GONE
            tvAssistantTime.visibility = if (isAssistant) View.VISIBLE else View.GONE
            typingGroup.visibility = if (isTyping) View.VISIBLE else View.GONE

            tvUserMessage.visibility = if (isUser) View.VISIBLE else View.GONE
            tvUserTime.visibility = if (isUser) View.VISIBLE else View.GONE
            userAvatar.visibility = if (isUser) View.VISIBLE else View.GONE

            if (isAssistant) {
                tvAssistantMessage.text = item.content
                tvAssistantTime.text = item.createdAt.toDisplayTime()
            }
            if (isUser) {
                tvUserMessage.text = item.content
                tvUserTime.text = item.createdAt.toDisplayTime()
            }
            if (isTyping) {
                startTypingAnimation()
            }
        }

        fun stopTypingAnimation() {
            dotAnimations.forEach { it.cancel() }
            dotAnimations = emptyList()
        }

        private fun startTypingAnimation() = with(binding) {
            val dots = listOf(dotOne, dotTwo, dotThree)
            dotAnimations = dots.mapIndexed { index, view ->
                ObjectAnimator.ofFloat(view, View.ALPHA, 0.25f, 1f, 0.25f).apply {
                    duration = 900L
                    startDelay = index * 150L
                    repeatCount = ObjectAnimator.INFINITE
                    interpolator = AccelerateDecelerateInterpolator()
                    start()
                }
            }
        }

        private fun String?.toDisplayTime(): String {
            if (isNullOrBlank()) return "Vua xong"
            return try {
                val time = OffsetDateTime.parse(this)
                    .atZoneSameInstant(ZoneId.systemDefault())
                    .toLocalTime()
                time.format(DateTimeFormatter.ofPattern("HH:mm"))
            } catch (_: Exception) {
                "Vua xong"
            }
        }
    }
}
