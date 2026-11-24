package com.gaja.app.ui

import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val hm = DateTimeFormatter.ofPattern("HH:mm")
fun LocalTime.hm(): String = format(hm)

fun meters(m: Int): String = if (m >= 1000) "%.1f km".format(m / 1000.0) else "$m m"
