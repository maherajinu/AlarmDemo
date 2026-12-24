package com.example.clockapp.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.clockapp.data.local.ClockItemEntity
import com.example.clockapp.data.repository.ClockRepository
import com.example.clockapp.scheduler.ClockScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ClockFilter {
    ALL,
    FAVORITES
}

@HiltViewModel
class ClockHomeViewModel @Inject constructor(
    private val clockRepository: ClockRepository,
    private val clockScheduler: ClockScheduler
) : ViewModel() {

    private val _filter = MutableStateFlow(ClockFilter.ALL)
    val filter: StateFlow<ClockFilter> = _filter

    @OptIn(ExperimentalCoroutinesApi::class)
    val alarms: StateFlow<List<ClockItemEntity>> = _filter
        .flatMapLatest { filter ->
            when (filter) {
                ClockFilter.ALL -> clockRepository.getAllAlarms()
                ClockFilter.FAVORITES -> clockRepository.getFavoriteAlarms()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setFilter(filter: ClockFilter) {
        _filter.value = filter
    }

    fun toggleAlarm(alarm: ClockItemEntity, isEnabled: Boolean) {
        viewModelScope.launch {
            clockRepository.setAlarmEnabled(alarm.id, isEnabled)
            val updated = alarm.copy(isEnabled = isEnabled)
            if (isEnabled) {
                clockScheduler.scheduleAlarm(updated)
            } else {
                clockScheduler.cancelAlarm(updated)
            }
        }
    }

    fun toggleFavorite(alarm: ClockItemEntity, isFavorite: Boolean) {
        viewModelScope.launch {
            clockRepository.setAlarmFavorite(alarm.id, isFavorite)
        }
    }

    fun deleteAlarm(alarm: ClockItemEntity) {
        viewModelScope.launch {
            clockScheduler.cancelAlarm(alarm)
            clockRepository.deleteAlarm(alarm)
        }
    }
}
