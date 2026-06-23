package com.example.studyassistant.ui.plan.editplan

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.studyassistant.R
import com.example.studyassistant.api.PlanApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.UpdatePlanTaskRequest
import com.example.studyassistant.databinding.FragmentEditPlanBinding
import com.example.studyassistant.ui.plan.PlanViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class EditPlanFragment : Fragment() {

    private val planViewModel: PlanViewModel by activityViewModels()
    private var _binding: FragmentEditPlanBinding? = null
    private val binding get() = _binding!!

    private var taskId: String = ""
    private var selectedDate = LocalDate.now()
    private var startTime = LocalTime.of(9, 0)
    private var endTime = LocalTime.of(10, 30)
    private var selectedPriority = Priority.MEDIUM

    private val dateFormatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy", Locale.ENGLISH)
    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEditPlanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        readArgs()
        renderDateTime()
        renderPriority()
        bindActions()
    }

    private fun readArgs() {
        val args = requireArguments()
        taskId = args.getString("id_task").orEmpty()
        binding.edtTask.setText(args.getString("task_name").orEmpty())
        binding.edtSubject.setText(args.getString("subject").orEmpty())
        selectedDate = args.getString("task_date").toLocalDateOrDefault(LocalDate.now())
        startTime = args.getString("start_time").toLocalTimeOrDefault(LocalTime.of(9, 0))
        endTime = args.getString("end_time").toLocalTimeOrDefault(LocalTime.of(10, 30))
        selectedPriority = Priority.fromApiValue(args.getString("priority"))
    }

    private fun bindActions() {
        binding.btnClose.setOnClickListener { findNavController().popBackStack() }
        binding.tvCanclePlan.setOnClickListener { findNavController().popBackStack() }
        binding.btnSave.setOnClickListener { saveTask() }
        binding.btnAddPlan.setOnClickListener { saveTask() }

        binding.rowDate.setOnClickListener { showDatePicker() }
        binding.rowStartTime.setOnClickListener { showTimePicker(isStart = true) }
        binding.rowEndTime.setOnClickListener { showTimePicker(isStart = false) }

        binding.lvLow.setOnClickListener {
            selectedPriority = Priority.LOW
            renderPriority()
        }
        binding.lvMedium.setOnClickListener {
            selectedPriority = Priority.MEDIUM
            renderPriority()
        }
        binding.lvHigh.setOnClickListener {
            selectedPriority = Priority.HIGH
            renderPriority()
        }
    }

    private fun showDatePicker() {
        val today = LocalDate.now()
        val dialog = DatePickerDialog(
            requireContext(),
            R.style.ThemeOverlay_StudyAssistant_DateTimeDialog,
            { _, year, month, dayOfMonth ->
                selectedDate = LocalDate.of(year, month + 1, dayOfMonth)
                renderDateTime()
            },
            selectedDate.year,
            selectedDate.monthValue - 1,
            selectedDate.dayOfMonth
        )
        dialog.datePicker.minDate = today
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        dialog.show()
    }

    private fun showTimePicker(isStart: Boolean) {
        val current = if (isStart) startTime else endTime
        TimePickerDialog(
            requireContext(),
            R.style.ThemeOverlay_StudyAssistant_DateTimeDialog,
            { _, hourOfDay, minute ->
                val picked = LocalTime.of(hourOfDay, minute)
                if (isStart) {
                    startTime = picked
                    if (!endTime.isAfter(startTime)) {
                        endTime = startTime.plusHours(1)
                    }
                } else {
                    endTime = picked
                }
                renderDateTime()
            },
            current.hour,
            current.minute,
            false
        ).show()
    }

    private fun saveTask() {
        val taskName = binding.edtTask.text.toString().trim()
        val subject = binding.edtSubject.text.toString().trim()
        if (taskId.isBlank()) {
            toast("Không tìm thấy nhiệm vụ.")
            return
        }
        if (taskName.isBlank()) {
            binding.edtTask.requestFocus()
            toast("Vui lòng nhập tên nhiệm vụ.")
            return
        }
        if (!endTime.isAfter(startTime)) {
            toast("Giờ kết thúc phải sau giờ bắt đầu.")
            return
        }

        setSaving(true)
        viewLifecycleOwner.lifecycleScope.launch {
            val result = PlanApiService.updateTask(
                taskId,
                UpdatePlanTaskRequest(
                    taskName = taskName,
                    subject = subject,
                    taskDate = selectedDate.toString(),
                    startTime = startTime.toString(),
                    endTime = endTime.toString(),
                    priority = selectedPriority.apiValue
                )
            )
            setSaving(false)
            when (result) {
                is ApiResult.Success -> {
                    toast(result.data.message ?: "Đã cập nhật nhiệm vụ.")
                    planViewModel.invalidateCache()
                    findNavController().popBackStack()
                }
                is ApiResult.Error -> toast(result.message)
            }
        }
    }

    private fun renderDateTime() {
        binding.tvSelectedDate.text = selectedDate.format(dateFormatter)
        binding.tvStartTime.text = startTime.format(timeFormatter)
        binding.tvEndTime.text = endTime.format(timeFormatter)
    }

    private fun renderPriority() {
        stylePriority(binding.lvLow, Priority.LOW)
        stylePriority(binding.lvMedium, Priority.MEDIUM)
        stylePriority(binding.lvHigh, Priority.HIGH)
    }

    private fun stylePriority(view: TextView, priority: Priority) {
        val selected = selectedPriority == priority
        view.setBackgroundResource(if (selected) R.drawable.bg_priority_selected else 0)
        view.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (selected) priority.colorRes else R.color.text_secondary
            )
        )
    }

    private fun setSaving(saving: Boolean) {
        binding.btnAddPlan.isEnabled = !saving
        binding.btnSave.isEnabled = !saving
        binding.btnAddPlan.text = if (saving) "Đang lưu..." else "Chỉnh sửa nhiệm vụ"
    }

    private fun toast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    private fun String?.toLocalDateOrDefault(defaultValue: LocalDate): LocalDate {
        return try {
            LocalDate.parse(this?.takeIf { it.isNotBlank() } ?: return defaultValue)
        } catch (_: Exception) {
            defaultValue
        }
    }

    private fun String?.toLocalTimeOrDefault(defaultValue: LocalTime): LocalTime {
        val raw = this?.takeIf { it.isNotBlank() } ?: return defaultValue
        return try {
            LocalTime.parse(raw)
        } catch (_: Exception) {
            try {
                LocalTime.parse(raw.take(5))
            } catch (_: Exception) {
                defaultValue
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private enum class Priority(
        val apiValue: String,
        val colorRes: Int
    ) {
        LOW("low", R.color.priority_low),
        MEDIUM("medium", R.color.success_green),
        HIGH("high", R.color.priority_high);

        companion object {
            fun fromApiValue(value: String?): Priority {
                return values().firstOrNull { it.apiValue == value?.lowercase() } ?: MEDIUM
            }
        }
    }
}
