package com.example.service

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

/**
 * Lifecycle-aware Service to handle accurate midnight rollovers.
 * Automatically triggers an update precisely at 00:00:00 midnight without needing app reload.
 */
object MidnightRolloverManager {

    private val _currentDayEpochMillis = MutableStateFlow(System.currentTimeMillis())
    val currentDayEpochMillis: StateFlow<Long> = _currentDayEpochMillis.asStateFlow()

    private var monitoringJob: Job? = null

    fun startMonitoring(scope: CoroutineScope, timeZoneId: String = "Asia/Kolkata") {
        if (monitoringJob != null && monitoringJob?.isActive == true) return

        monitoringJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                val now = System.currentTimeMillis()
                val tz = TimeZone.getTimeZone(timeZoneId)
                // Calculate millis until next midnight in target timezone (e.g. Asia/Kolkata)
                val nextMidnight = Calendar.getInstance(tz).apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 20) // slight offset to ensure new day
                }

                val delayMillis = (nextMidnight.timeInMillis - now).coerceAtLeast(1000L)
                delay(delayMillis)

                // Rollover triggered!
                _currentDayEpochMillis.value = System.currentTimeMillis()
            }
        }
    }

    fun stopMonitoring() {
        monitoringJob?.cancel()
        monitoringJob = null
    }
}
