package io.github.smowheer.stats

import android.content.Context
import android.text.format.DateUtils
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

private fun localDate(time: OffsetDateTime): LocalDate = time.atZoneSameInstant(ZoneId.systemDefault()).toLocalDate()

private fun format(context: Context, time: OffsetDateTime, flags: Int): String =
    DateUtils.formatDateTime(context, time.toInstant().toEpochMilli(), flags)

/** As short as possible: the time if it is today, otherwise the date. */
fun shortTime(context: Context, time: OffsetDateTime): String {
    val date = localDate(time)
    val today = LocalDate.now()
    val flags = when {
        date == today -> DateUtils.FORMAT_SHOW_TIME
        date.year == today.year ->
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR
        else -> DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NUMERIC_DATE or DateUtils.FORMAT_SHOW_YEAR
    }
    return format(context, time, flags)
}

/** "today, 16:25", or the date and the time. */
fun fullTime(context: Context, time: OffsetDateTime): String {
    val day = if (localDate(time) == LocalDate.now()) context.getString(R.string.today)
    else format(context, time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_SHOW_YEAR)
    return "$day, ${format(context, time, DateUtils.FORMAT_SHOW_TIME)}"
}
