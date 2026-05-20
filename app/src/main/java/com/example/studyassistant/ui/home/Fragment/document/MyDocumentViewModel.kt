package com.example.studyassistant.ui.home.Fragment.document

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class MyDocumentViewModel : ViewModel() {

    private val _recentActivities = MutableLiveData<List<MyDocumentItem>>()
    val recentActivities: LiveData<List<MyDocumentItem>> = _recentActivities

    init {
        _recentActivities.value = listOf(
            MyDocumentItem(
                title = "Quiz Completed",
                subtitle = "Cellular Biology",
                progressPercent = 92,
                timeAgo = "2H AGO"
            ),
            MyDocumentItem(
                title = "Summary Ready",
                subtitle = "Linear Algebra",
                progressPercent = 88,
                timeAgo = "5H AGO"
            ),
            MyDocumentItem(
                title = "Flashcards Created",
                subtitle = "World History",
                progressPercent = 76,
                timeAgo = "1D AGO"
            )
        )
    }

    fun updateRecentActivities(items: List<MyDocumentItem>) {
        _recentActivities.value = items
    }
}
