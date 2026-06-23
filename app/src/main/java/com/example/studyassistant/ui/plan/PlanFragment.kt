package com.example.studyassistant.ui.plan

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studyassistant.R
import com.example.studyassistant.api.PlanApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.PlanTask
import com.example.studyassistant.databinding.FragmentPlanBinding
import com.example.studyassistant.utils.DialogUtils
import com.example.studyassistant.utils.SessionManager
import com.kizitonwose.calendar.core.WeekDay
import com.kizitonwose.calendar.view.DaySize
import com.kizitonwose.calendar.view.ViewContainer
import com.kizitonwose.calendar.view.WeekCalendarView
import com.kizitonwose.calendar.view.WeekDayBinder
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlanFragment : Fragment() {
    companion object {
        private const val AUTO_REFRESH_DELAY_MS = 10_000L
    }

    private val viewModel: PlanViewModel by activityViewModels()
    private var _binding: FragmentPlanBinding? = null
    private val binding get() = _binding!!
    private val today = LocalDate.now()
    private var selectedDate = today
    private var visibleWeekStart = today
    private var weekCalendarView: WeekCalendarView? = null
    private lateinit var taskAdapter: PlanTaskAdapter
    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val scheduleDateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("vi", "VN"))

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlanBinding.inflate(inflater, container, false)
        return binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setButton()
        setupTaskList()
        setupCalendarPanel()
        observeTasks()
        startAutoRefresh()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) loadTasks(forceRefresh = true)
    }

    private fun setButton() {
        binding.btnBack.setOnClickListener {
            if (!findNavController().popBackStack()) {
                findNavController().navigate(R.id.homeFragment)
            }
        }
    }

    private fun setupCalendarPanel() {
        val weekCalendar = WeekCalendarView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
            dayViewResource = R.layout.item_plan_week_day
            daySize = DaySize.SeventhWidth
            scrollPaged = true
        }
        weekCalendarView = weekCalendar
        binding.weekCalendarContainer.removeAllViews()
        binding.weekCalendarContainer.addView(weekCalendar)

        weekCalendar.apply {
            dayBinder = object : WeekDayBinder<PlanWeekDayContainer> {
                override fun create(view: View) = PlanWeekDayContainer(view)
                override fun bind(container: PlanWeekDayContainer, data: WeekDay) {
                    container.bind(data)
                }
            }
            weekScrollListener = { week ->
                val visibleDays = week.days
                visibleWeekStart = visibleDays.first().date
                val titleDate = visibleDays.firstOrNull { it.date == today }?.date
                    ?: visibleDays[visibleDays.size / 2].date
                updateMonthTitle(titleDate)
            }
        }

        weekCalendar.setup(today.minusYears(2), today.plusYears(2), DayOfWeek.SUNDAY)
        weekCalendar.scrollToWeek(today)
        updateMonthTitle(today)
        updateScheduleTitle()

        binding.imgPrevMonth.setOnClickListener {
            weekCalendarView?.smoothScrollToWeek(visibleWeekStart.minusMonths(1))
        }
        binding.imgNextMonth.setOnClickListener {
            weekCalendarView?.smoothScrollToWeek(visibleWeekStart.plusMonths(1))
        }

        binding.btnAddTask.setOnClickListener {
            findNavController().navigate(R.id.addPlanFragment)
        }
    }

    private fun setupTaskList() {
        taskAdapter = PlanTaskAdapter(
            onStatusClick = { task -> toggleTaskStatus(task) },
            onEditClick = { task -> openEditTask(task) },
            onDeleteClick = { task -> confirmDeleteTask(task) }
        )
        binding.rvTasks.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = taskAdapter
        }
    }

    private inner class PlanWeekDayContainer(view: View) : ViewContainer(view) {
        private val weekdayText: TextView = view.findViewById(R.id.tvWeekDay)
        private val dayText: TextView = view.findViewById(R.id.tvDay)
        private val context = view.context
        private val boldFont = ResourcesCompat.getFont(context, R.font.fontbold)
        private val regularFont = ResourcesCompat.getFont(context, R.font.fontregular)

        init {
            view.setOnClickListener {
                val oldSelectedDate = selectedDate
                selectedDate = boundDate
                updateMonthTitle(selectedDate)
                weekCalendarView?.notifyDateChanged(oldSelectedDate)
                weekCalendarView?.notifyDateChanged(selectedDate)
                updateScheduleTitle()
                loadTasks(forceRefresh = true)
            }
        }

        private var boundDate: LocalDate = today

        fun bind(data: WeekDay) {
            val date = data.date
            boundDate = date
            val isToday = date == today
            val isSelected = date == selectedDate

            weekdayText.text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
            weekdayText.typeface = if (isSelected || isToday) boldFont else regularFont
            weekdayText.setTextColor(
                ContextCompat.getColor(
                    context,
                    when {
                        isSelected -> R.color.success_green
                        isToday -> R.color.plan_blue
                        else -> R.color.plan_text_secondary
                    }
                )
            )

            dayText.text = date.dayOfMonth.toString()
            dayText.typeface = if (isSelected || isToday) boldFont else regularFont
            dayText.setTextColor(
                ContextCompat.getColor(
                    context,
                    when {
                        isSelected -> R.color.success_green
                        isToday -> R.color.plan_blue
                        else -> R.color.plan_text_primary
                    }
                )
            )
            dayText.background = null
        }
    }

    private fun updateMonthTitle(date: LocalDate) {
        binding.tvMonth.text = date.format(monthFormatter)
    }

    private fun updateScheduleTitle() {
        binding.tvScheduleTitle.text = "Lịch học: ${selectedDate.format(scheduleDateFormatter)}"
    }

    private fun loadTasks(forceRefresh: Boolean = false) {
        val userId = SessionManager.getUserId(requireContext())
        if (userId.isNullOrBlank()) {
            renderTasks(emptyList())
            return
        }

        viewModel.loadTasks(userId, selectedDate.toString(), forceRefresh = forceRefresh)
    }

    private fun startAutoRefresh() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    delay(AUTO_REFRESH_DELAY_MS)
                    loadTasks(forceRefresh = true)
                }
            }
        }
    }

    private fun observeTasks() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            if (state.taskDate == selectedDate.toString()) {
                renderTasks(state.tasks)
            }
            state.error?.let(::toast)
        }
    }

    private fun toggleTaskStatus(task: PlanTask) {
        val taskId = task.idTask ?: return
        val newStatus = if (task.status.equals("done", ignoreCase = true)) "pending" else "done"
        viewLifecycleOwner.lifecycleScope.launch {
            when (val result = PlanApiService.updateTaskStatus(taskId, newStatus)) {
                is ApiResult.Success -> {
                    viewModel.invalidateCache()
                    loadTasks()
                }
                is ApiResult.Error -> toast(result.message)
            }
        }
    }

    private fun openEditTask(task: PlanTask) {
        val args = Bundle().apply {
            putString("id_task", task.idTask.orEmpty())
            putString("task_name", task.taskName.orEmpty())
            putString("subject", task.subject.orEmpty())
            putString("task_date", task.taskDate.orEmpty())
            putString("start_time", task.startTime.orEmpty())
            putString("end_time", task.endTime.orEmpty())
            putString("priority", task.priority.orEmpty())
            putString("status", task.status.orEmpty())
        }
        findNavController().navigate(R.id.editPlanFragment, args)
    }

    private fun confirmDeleteTask(task: PlanTask) {
        val taskId = task.idTask ?: return
        DialogUtils.showConfirmDialog(
            context = requireContext(),
            title = "Xóa nhiệm vụ",
            message = "Bạn có muốn xóa nhiệm vụ này không?",
            positiveText = "Xóa",
            negativeText = "Không",
            destructive = true,
        ) {
            deleteTask(taskId)
        }
    }

    private fun deleteTask(taskId: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            when (val result = PlanApiService.deleteTask(taskId)) {
                is ApiResult.Success -> {
                    toast(result.data.message ?: "Đã xóa nhiệm vụ.")
                    viewModel.invalidateCache()
                    loadTasks()
                }
                is ApiResult.Error -> toast(result.message)
            }
        }
    }

    private fun renderTasks(tasks: List<PlanTask>) {
        taskAdapter.submitList(tasks)
        binding.tvTaskCount.text = "${tasks.size} nhiệm vụ"
        binding.tvEmptyTasks.visibility = if (tasks.isEmpty()) View.VISIBLE else View.GONE
        binding.rvTasks.visibility = if (tasks.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        weekCalendarView = null
        _binding = null
    }
}
