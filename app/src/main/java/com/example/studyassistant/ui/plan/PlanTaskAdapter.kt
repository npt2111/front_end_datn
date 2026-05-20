package com.example.studyassistant.ui.plan

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.studyassistant.R
import com.example.studyassistant.data.PlanTask
import com.example.studyassistant.databinding.ItemPlanTaskBinding
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class PlanTaskAdapter(
    private val onStatusClick: (PlanTask) -> Unit,
    private val onEditClick: (PlanTask) -> Unit,
    private val onDeleteClick: (PlanTask) -> Unit
) : RecyclerView.Adapter<PlanTaskAdapter.TaskViewHolder>() {

    private val items = mutableListOf<PlanTask>()
    private val displayTimeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    private var expandedTaskId: String? = null

    fun submitList(tasks: List<PlanTask>) {
        items.clear()
        items.addAll(tasks)
        if (expandedTaskId !in tasks.map { it.idTask }) {
            expandedTaskId = null
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemPlanTaskBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class TaskViewHolder(
        private val binding: ItemPlanTaskBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(task: PlanTask) = with(binding) {
            val priority = task.priority.orEmpty().lowercase()
            val done = task.status.equals("done", ignoreCase = true)
            val context = root.context
            val expanded = !task.idTask.isNullOrBlank() && task.idTask == expandedTaskId

            tvSubject.text = task.subject?.takeIf { it.isNotBlank() } ?: "General"
            tvPriority.text = priorityLabel(priority)
            tvPriority.setTextColor(ContextCompat.getColor(context, priorityColor(priority)))
            tvTaskName.text = task.taskName.orEmpty()
            tvTime.text = formatTimeRange(task.startTime, task.endTime)

            priorityStrip.setBackgroundResource(priorityStrip(priority))
            checkTask1.setBackgroundResource(
                if (done) R.drawable.bg_plan_check_done else R.drawable.bg_plan_check_circle
            )
            imgDone.visibility = if (done) View.VISIBLE else View.GONE
            tvTaskName.paintFlags = if (done) {
                tvTaskName.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                tvTaskName.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }

            checkTask1.setOnClickListener { onStatusClick(task) }
            actionGroup.visibility = if (expanded) View.VISIBLE else View.GONE
            more.setImageResource(
                if (expanded) R.drawable.ic_plan_close else R.drawable.ic_plan_more_vertical
            )
            more.setOnClickListener {
                if (task.idTask.isNullOrBlank()) return@setOnClickListener
                val oldExpandedId = expandedTaskId
                expandedTaskId = if (expanded) null else task.idTask
                notifyTaskChanged(oldExpandedId)
                notifyTaskChanged(task.idTask)
            }
            btnEditTask.setOnClickListener { onEditClick(task) }
            btnDeleteTask.setOnClickListener { onDeleteClick(task) }
        }
    }

    private fun notifyTaskChanged(taskId: String?) {
        if (taskId.isNullOrBlank()) return
        val index = items.indexOfFirst { it.idTask == taskId }
        if (index >= 0) notifyItemChanged(index)
    }

    private fun priorityLabel(priority: String): String {
        return when (priority) {
            "low" -> "THẤP"
            "medium" -> "TRUNG BÌNH"
            "high" -> "CAO"
            else -> "TRUNG BÌNH"
        }
    }

    private fun priorityColor(priority: String): Int {
        return when (priority) {
            "low" -> R.color.priority_low
            "medium" -> R.color.success_green
            "high" -> R.color.priority_high
            else -> R.color.success_green
        }
    }

    private fun priorityStrip(priority: String): Int {
        return when (priority) {
            "low" -> R.drawable.bg_plan_strip_low
            "medium" -> R.drawable.bg_plan_strip_medium
            "high" -> R.drawable.bg_plan_strip_high
            else -> R.drawable.bg_plan_strip_medium
        }
    }

    private fun formatTimeRange(start: String?, end: String?): String {
        val startText = start.formatTimeOrRaw()
        val endText = end.formatTimeOrRaw()
        return if (endText.isBlank()) startText else "$startText - $endText"
    }

    private fun String?.formatTimeOrRaw(): String {
        val raw = this?.trim().orEmpty()
        if (raw.isBlank()) return ""
        return try {
            LocalTime.parse(raw).format(displayTimeFormatter)
        } catch (_: Exception) {
            raw
        }
    }
}
