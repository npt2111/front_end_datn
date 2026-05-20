package com.example.studyassistant.ui.plan

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.databinding.FragmentPlanBinding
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

class PlanFragment : Fragment() {

    private var _binding: FragmentPlanBinding? = null
    private val binding get() = _binding!!
    private val today = LocalDate.now()
    private var visibleWeekStart = today
    private var weekCalendarView: WeekCalendarView? = null
    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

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
        setupCalendarPanel()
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

    private inner class PlanWeekDayContainer(view: View) : ViewContainer(view) {
        private val weekdayText: TextView = view.findViewById(R.id.tvWeekDay)
        private val dayText: TextView = view.findViewById(R.id.tvDay)
        private val context = view.context
        private val boldFont = ResourcesCompat.getFont(context, R.font.fontbold)
        private val regularFont = ResourcesCompat.getFont(context, R.font.fontregular)

        fun bind(data: WeekDay) {
            val date = data.date
            val isToday = date == today

            weekdayText.text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
            weekdayText.typeface = if (isToday) boldFont else regularFont
            weekdayText.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (isToday) R.color.plan_blue else R.color.plan_text_secondary
                )
            )

            dayText.text = date.dayOfMonth.toString()
            dayText.typeface = if (isToday) boldFont else regularFont
            dayText.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (isToday) R.color.plan_blue else R.color.plan_text_primary
                )
            )
            dayText.background = null
        }
    }

    private fun updateMonthTitle(date: LocalDate) {
        binding.tvMonth.text = date.format(monthFormatter)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        weekCalendarView = null
        _binding = null
    }
}
