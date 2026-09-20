package com.ashapps.convene.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dayFormat = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
private val dayTimeFormat = SimpleDateFormat("d MMM · h:mm a", Locale.getDefault())

fun formatDay(millis: Long): String = dayFormat.format(Date(millis))

fun formatDayTime(millis: Long): String = dayTimeFormat.format(Date(millis))
