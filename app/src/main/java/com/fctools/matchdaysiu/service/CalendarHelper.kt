package com.fctools.matchdaysiu.service

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.util.TimeZone

/** Adds a match to a local system calendar via CalendarContract, mirroring `service/Calendar.ets`. */
object CalendarHelper {
    private const val ACCOUNT_NAME = "MatchdaySiu"
    private const val ACCOUNT_TYPE = "LOCAL"

    fun hasPermission(context: Context): Boolean {
        val read = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        val write = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED
        return read && write
    }

    private fun asSyncAdapter(uri: Uri): Uri {
        return uri.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, ACCOUNT_NAME)
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, ACCOUNT_TYPE)
            .build()
    }

    private fun ensureCalendar(context: Context): Long? {
        val resolver = context.contentResolver
        val projection = arrayOf(CalendarContract.Calendars._ID)
        val selection = "${CalendarContract.Calendars.ACCOUNT_NAME}=? AND ${CalendarContract.Calendars.ACCOUNT_TYPE}=?"
        try {
            resolver.query(
                CalendarContract.Calendars.CONTENT_URI, projection, selection,
                arrayOf(ACCOUNT_NAME, ACCOUNT_TYPE), null
            )?.use { cursor ->
                if (cursor.moveToFirst()) return cursor.getLong(0)
            }
        } catch (e: Exception) {
            // fall through and try creating
        }
        val values = ContentValues().apply {
            put(CalendarContract.Calendars.ACCOUNT_NAME, ACCOUNT_NAME)
            put(CalendarContract.Calendars.ACCOUNT_TYPE, ACCOUNT_TYPE)
            put(CalendarContract.Calendars.NAME, ACCOUNT_NAME)
            put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, ACCOUNT_NAME)
            put(CalendarContract.Calendars.CALENDAR_COLOR, 0xFF0A59F7.toInt())
            put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER)
            put(CalendarContract.Calendars.OWNER_ACCOUNT, ACCOUNT_NAME)
            put(CalendarContract.Calendars.VISIBLE, 1)
            put(CalendarContract.Calendars.SYNC_EVENTS, 0)
            put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, TimeZone.getDefault().id)
        }
        return try {
            val uri = resolver.insert(asSyncAdapter(CalendarContract.Calendars.CONTENT_URI), values)
            uri?.let { ContentUris.parseId(it) }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * @return "ok", "permission" or "fail:<message key>"
     */
    fun addEvent(context: Context, title: String, description: String, startMs: Long, endMs: Long, remindMinutes: Int): String {
        if (!hasPermission(context)) return "permission"
        return try {
            val resolver = context.contentResolver
            val calendarId = ensureCalendar(context) ?: return "fail:calendar"
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, title)
                put(CalendarContract.Events.DESCRIPTION, description)
                put(CalendarContract.Events.DTSTART, startMs)
                put(CalendarContract.Events.DTEND, endMs)
                put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
                put(CalendarContract.Events.HAS_ALARM, if (remindMinutes > 0) 1 else 0)
            }
            val uri = resolver.insert(CalendarContract.Events.CONTENT_URI, values) ?: return "fail:insert"
            val eventId = ContentUris.parseId(uri)
            if (remindMinutes > 0) {
                val reminder = ContentValues().apply {
                    put(CalendarContract.Reminders.EVENT_ID, eventId)
                    put(CalendarContract.Reminders.MINUTES, remindMinutes)
                    put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                }
                resolver.insert(CalendarContract.Reminders.CONTENT_URI, reminder)
            }
            "ok"
        } catch (e: Exception) {
            "fail:${e.message ?: "exception"}"
        }
    }
}
