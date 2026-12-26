package com.example.mycamera.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formateDate(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(millis))

fun formateTime(millis: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))