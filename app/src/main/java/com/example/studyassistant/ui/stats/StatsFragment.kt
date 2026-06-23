package com.example.studyassistant.ui.stats

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.data.ActivityChartPoint
import com.example.studyassistant.data.RecentStudyActivity
import com.example.studyassistant.data.StatsOverview
import com.example.studyassistant.databinding.FragmentStatsBinding
import com.example.studyassistant.utils.SessionManager
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import java.time.Duration
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max

class StatsFragment : Fragment() {
    companion object {
        private const val AUTO_REFRESH_DELAY_MS = 10_000L
    }

    private val viewModel: StatsViewModel by activityViewModels()
    private var _binding: FragmentStatsBinding? = null
    private val binding get() = _binding!!
    private var lastShownError: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentStatsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupButton()
        observeStats()
        startAutoRefresh()
    }

    override fun onResume() {
        super.onResume()
        refreshStats()
    }

    private fun setupButton() {
        binding.btnBack.setOnClickListener {
            findNavController().navigate(R.id.homeFragment)
        }
    }

    private fun observeStats() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            renderLoadingState(state)
            state.stats?.let(::bindStats)
            if (!state.error.isNullOrBlank() && state.error != lastShownError) {
                lastShownError = state.error
                Toast.makeText(requireContext(), state.error, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startAutoRefresh() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    delay(AUTO_REFRESH_DELAY_MS)
                    refreshStats()
                }
            }
        }
    }

    private fun refreshStats() {
        viewModel.loadStats(SessionManager.getUserId(requireContext()).orEmpty(), forceRefresh = true)
    }

    private fun renderLoadingState(state: StatsUiState) {
        val hasStats = state.stats != null
        binding.loadingIndicator.visibility = if (state.isLoading && !hasStats) View.VISIBLE else View.GONE
        binding.content.visibility = if (hasStats) View.VISIBLE else View.GONE
    }

    private fun bindStats(stats: StatsOverview) {
        val goal = stats.weeklyGoal
        val studiedHours = formatHours(goal.studiedHours)
        val goalHours = formatHours(goal.goalHours)
        val percent = goal.progressPercent.coerceIn(0, 100)

        binding.tvWeeklyValue.text = studiedHours
        binding.tvWeeklyUnit.text = getString(R.string.stats_weekly_unit_dynamic, goalHours)
        binding.tvWeeklyGoal.text = getString(R.string.stats_goal_reached_dynamic, percent)
        binding.tvProgressPercent.text = getString(R.string.stats_percent_value, percent)
        binding.progressWeeklyRing.setProgressCompat(percent, true)
        binding.tvGrowthPercent.text = formatGrowth(stats.growthPercent)
        binding.tvStreakTitle.text = getString(R.string.stats_streak_title_dynamic, stats.streakDays)
        binding.tvDocumentSubtitle.text = getString(R.string.stats_document_count_dynamic, stats.documentCount)
        bindActivityChart(stats.activityChart)
        bindRecent(stats.recentActivities)
    }

    private fun bindActivityChart(points: List<ActivityChartPoint>) {
        val labels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        val values = labels.indices.map { index -> points.getOrNull(index)?.hours?.toFloat() ?: 0f }
        val entries = values.mapIndexed { index, value -> Entry(index.toFloat(), value) }
        val blue = ContextCompat.getColor(requireContext(), R.color.stats_blue)

        val dataSet = LineDataSet(entries, "").apply {
            color = blue
            lineWidth = 3.2f
            mode = LineDataSet.Mode.CUBIC_BEZIER
            cubicIntensity = 0.18f
            setDrawCircles(false)
            setDrawValues(false)
            setDrawFilled(true)
            fillColor = blue
            fillAlpha = 34
            highLightColor = blue
        }

        binding.chartActivity.apply {
            data = LineData(dataSet)
            description.isEnabled = false
            legend.isEnabled = false
            setNoDataText("")
            setTouchEnabled(true)
            setScaleEnabled(false)
            setPinchZoom(false)
            setDrawGridBackground(false)
            setViewPortOffsets(10f, 12f, 10f, 28f)

            axisLeft.apply {
                axisMinimum = 0f
                axisMaximum = max(1f, (values.maxOrNull() ?: 0f) * 1.18f)
                setDrawAxisLine(false)
                setDrawGridLines(false)
                setDrawLabels(false)
            }
            axisRight.isEnabled = false

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                granularity = 1f
                axisMinimum = 0f
                axisMaximum = 6f
                labelCount = 7
                textColor = Color.rgb(154, 166, 184)
                textSize = 12f
                typeface = binding.tvWeeklyLabel.typeface
                setDrawAxisLine(false)
                setDrawGridLines(false)
                valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String {
                        return labels.getOrElse(value.toInt()) { "" }
                    }
                }
            }

            animateX(500)
            invalidate()
        }
    }

    private fun bindRecent(activities: List<RecentStudyActivity>) {
        val first = activities.getOrNull(0)
        val second = activities.getOrNull(1)

        binding.tvMilestoneTitle1.text = first?.title ?: getString(R.string.stats_empty_recent_title)
        binding.tvMilestoneSub1.text = first?.description?.ifBlank { formatDuration(first.durationSeconds) }
            ?: getString(R.string.stats_empty_recent_subtitle)
        binding.tvMilestoneTime1.text = first?.createdAt?.let(::formatRelativeTime).orEmpty()

        binding.tvMilestoneTitle2.text = second?.title ?: getString(R.string.stats_empty_recent_title)
        binding.tvMilestoneSub2.text = second?.description?.ifBlank { formatDuration(second.durationSeconds) }
            ?: getString(R.string.stats_empty_recent_subtitle)
        binding.tvMilestoneTime2.text = second?.createdAt?.let(::formatRelativeTime).orEmpty()
    }

    private fun formatHours(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
    }

    private fun formatGrowth(value: Double): String {
        val sign = if (value >= 0) "+" else ""
        return "$sign${String.format(Locale.US, "%.1f", value)}%"
    }

    private fun formatDuration(seconds: Int): String {
        val minutes = max(1, seconds / 60)
        return if (minutes >= 60) {
            val hours = minutes / 60
            "$hours gio hoc tap"
        } else {
            "$minutes phut hoc tap"
        }
    }

    private fun formatRelativeTime(value: String): String {
        return try {
            val created = OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.systemDefault())
            val minutes = Duration.between(created, ZonedDateTime.now()).toMinutes()
            when {
                minutes < 1 -> getString(R.string.stats_recent_time_default)
                minutes < 60 -> "$minutes phut truoc"
                minutes < 24 * 60 -> "${minutes / 60} gio truoc"
                minutes < 48 * 60 -> getString(R.string.stats_yesterday)
                else -> "${minutes / (24 * 60)} ngay truoc"
            }
        } catch (_: Exception) {
            getString(R.string.stats_recent_time_default)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
