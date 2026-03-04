package ch.tickets.reminder.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DebugLogger {
    enum class Category { GENERAL, LOCATION, BLUETOOTH }

    data class LogEntry(
        val category: Category,
        val timestamp: String,
        val message: String
    )

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    private val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    fun log(message: String, category: Category = Category.GENERAL) {
        val time = dateFormat.format(Date())
        val newLog = LogEntry(category, time, message)
        val currentList = _logs.value.toMutableList()
        currentList.add(0, newLog)
        
        // Keep only the last 100 logs to avoid memory issues
        while (currentList.size > 100) {
            currentList.removeAt(currentList.size - 1)
        }
        _logs.value = currentList
    }

    fun clear() {
        _logs.value = emptyList()
    }
}
