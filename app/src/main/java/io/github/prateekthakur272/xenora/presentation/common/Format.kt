package io.github.prateekthakur272.xenora.presentation.common

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** "14:05" for today, "12 Dec" otherwise. [unixSeconds] of 0 gives an empty string. */
fun formatChatTime(unixSeconds: Int): String {
    if (unixSeconds == 0) return ""
    val date = Date(unixSeconds * 1000L)
    val today = Calendar.getInstance()
    val then = Calendar.getInstance().apply { time = date }
    val sameDay = today.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        today.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    return SimpleDateFormat(if (sameDay) "HH:mm" else "d MMM", Locale.getDefault()).format(date)
}

/** "14:05": the time of day, for inside a message bubble (the day is shown by the day header). */
fun formatMessageTime(unixSeconds: Int): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(unixSeconds * 1000L))
