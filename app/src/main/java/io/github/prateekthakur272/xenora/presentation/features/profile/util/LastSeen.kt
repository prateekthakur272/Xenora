package io.github.prateekthakur272.xenora.presentation.features.profile.util

import io.github.prateekthakur272.xenora.domain.model.UserStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** The line under a name: "online", "last seen today at 14:05", "last seen recently"... */
fun lastSeenText(status: UserStatus, now: Calendar = Calendar.getInstance()): String = when (status) {
    UserStatus.Online -> "online"
    is UserStatus.Offline -> "last seen " + whenText(status.lastSeen, now)
    UserStatus.Recently -> "last seen recently"
    UserStatus.LastWeek -> "last seen within a week"
    UserStatus.LastMonth -> "last seen within a month"
    UserStatus.LongAgo -> "last seen a long time ago"
}

private fun whenText(unixSeconds: Int, now: Calendar): String {
    val then = Calendar.getInstance().apply { timeInMillis = unixSeconds * 1000L }
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(unixSeconds * 1000L))
    val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    fun same(a: Calendar, b: Calendar) = a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    return when {
        same(then, now) -> "today at $time"
        same(then, yesterday) -> "yesterday at $time"
        then.get(Calendar.YEAR) == now.get(Calendar.YEAR) -> SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(unixSeconds * 1000L))
        else -> SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(unixSeconds * 1000L))
    }
}
