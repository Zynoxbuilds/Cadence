package com.example.system

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.domain.CalendarEventItem
import com.example.domain.CalendarFocusEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Strictly read-only Android CalendarContract helper.
 * Reads event metadata locally on-device for the next 7 days and never uploads or mutates calendar entries.
 */
object CalendarSyncHelper {
    private const val DAY_MS = 24 * 60 * 60 * 1000L

    fun hasReadCalendarPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

    suspend fun loadUpcomingEvents(
        context: Context,
        daysAhead: Int = CalendarFocusEngine.SYNC_WINDOW_DAYS,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<CalendarEventItem> = withContext(Dispatchers.IO) {
        if (!hasReadCalendarPermission(context)) return@withContext emptyList()

        val endEpochMs = nowEpochMs + daysAhead.coerceIn(1, 14) * DAY_MS
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, nowEpochMs)
        ContentUris.appendId(builder, endEpochMs)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.DESCRIPTION,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.SELF_ATTENDEE_STATUS,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.DISPLAY_COLOR
        )

        val selection = "${CalendarContract.Instances.SELF_ATTENDEE_STATUS} != ?"
        val selectionArgs = arrayOf(CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED.toString())
        val sortOrder = "${CalendarContract.Instances.BEGIN} ASC"
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        val results = mutableListOf<CalendarEventItem>()
        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idxId = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val idxTitle = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val idxDesc = cursor.getColumnIndex(CalendarContract.Instances.DESCRIPTION)
                val idxBegin = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val idxEnd = cursor.getColumnIndex(CalendarContract.Instances.END)
                val idxAllDay = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val idxCalName = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                val idxColor = cursor.getColumnIndex(CalendarContract.Instances.DISPLAY_COLOR)

                var count = 0
                while (cursor.moveToNext() && count < 150) {
                    val begin = if (idxBegin >= 0) cursor.getLong(idxBegin) else 0L
                    val end = if (idxEnd >= 0) cursor.getLong(idxEnd) else 0L
                    val allDay = idxAllDay >= 0 && cursor.getInt(idxAllDay) == 1
                    val title = if (idxTitle >= 0) cursor.getString(idxTitle).orEmpty() else ""
                    if (begin <= 0L || end <= begin || allDay || title.isBlank()) continue

                    results.add(
                        CalendarEventItem(
                            id = if (idxId >= 0) cursor.getLong(idxId) else begin,
                            title = title,
                            description = if (idxDesc >= 0) cursor.getString(idxDesc).orEmpty() else "",
                            startEpochMs = begin,
                            endEpochMs = end,
                            allDay = false,
                            calendarName = if (idxCalName >= 0) cursor.getString(idxCalName).orEmpty() else "",
                            calendarColor = if (idxColor >= 0) cursor.getInt(idxColor) else 0,
                            dateKey = dateFmt.format(Date(begin))
                        )
                    )
                    count++
                }
            }
        }
        results
    }
}
