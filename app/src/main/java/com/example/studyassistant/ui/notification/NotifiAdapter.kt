package com.example.studyassistant.ui.notification

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.studyassistant.R
import com.example.studyassistant.data.StudyNotification
import com.example.studyassistant.databinding.ItemNotificationBinding
import java.time.Duration
import java.time.OffsetDateTime
import java.time.ZoneOffset

class NotifiAdapter(
    private val onItemClick: (StudyNotification) -> Unit,
) : RecyclerView.Adapter<NotifiAdapter.NotifiViewHolder>() {

    private val items = mutableListOf<StudyNotification>()

    fun submitItems(newItems: List<StudyNotification>) {
        val diffResult = DiffUtil.calculateDiff(NotificationDiffCallback(items, newItems))
        items.clear()
        items.addAll(newItems)
        diffResult.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotifiViewHolder {
        val binding = ItemNotificationBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return NotifiViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotifiViewHolder, position: Int) {
        holder.bind(items[position], onItemClick)
    }

    override fun getItemCount(): Int = items.size

    class NotifiViewHolder(
        private val binding: ItemNotificationBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(
            item: StudyNotification,
            onItemClick: (StudyNotification) -> Unit,
        ) = with(binding) {
            tvNotificationTitle.text = item.title
            tvNotificationMessage.text = item.message
            tvNotificationTime.text = item.createdAt.toTimeAgo()
            tvNotificationStatus.text = if (item.isRead) "Đã đọc" else "Chưa đọc"
            tvNotificationStatus.visibility = if (item.isRead) View.GONE else View.VISIBLE
            viewUnreadDot.visibility = if (item.isRead) View.GONE else View.VISIBLE
            cardNotification.setBackgroundResource(
                if (item.isRead) R.drawable.bg_notification_item_read else R.drawable.bg_notification_item_unread
            )
            imgNotificationIcon.setImageResource(item.iconRes())
            cardNotification.setOnClickListener { onItemClick(item) }
        }

        private fun StudyNotification.iconRes(): Int {
            val category = if (sourceType == "plan") "plan" else type
            return when (category) {
                "plan" -> R.drawable.ic_calendar
                "quiz" -> R.drawable.ic_quiz
                "flashcard" -> R.drawable.ic_flashcard
                "document" -> R.drawable.ic_result_doc
                "chat" -> R.drawable.ic_chat
                "mindmap" -> R.drawable.ic_mindmap
                else -> R.drawable.ic_bell
            }
        }

        private fun String?.toTimeAgo(): String {
            if (isNullOrBlank()) return ""
            return try {
                val created = OffsetDateTime.parse(this)
                val now = OffsetDateTime.now(ZoneOffset.UTC)
                val duration = Duration.between(created, now)
                when {
                    duration.toMinutes() < 1 -> "Vừa xong"
                    duration.toHours() < 1 -> "${duration.toMinutes()} phút trước"
                    duration.toDays() < 1 -> "${duration.toHours()} giờ trước"
                    duration.toDays() < 7 -> "${duration.toDays()} ngày trước"
                    else -> "${duration.toDays() / 7} tuần trước"
                }
            } catch (_: Exception) {
                ""
            }
        }
    }

    private class NotificationDiffCallback(
        private val oldItems: List<StudyNotification>,
        private val newItems: List<StudyNotification>,
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int = oldItems.size

        override fun getNewListSize(): Int = newItems.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            return oldItems[oldItemPosition].id == newItems[newItemPosition].id
        }

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            return oldItems[oldItemPosition] == newItems[newItemPosition]
        }
    }
}
