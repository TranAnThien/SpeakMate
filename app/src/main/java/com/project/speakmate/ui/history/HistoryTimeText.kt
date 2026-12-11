package com.project.speakmate.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun rememberHistoryDate(epochMillis: Long?): String =
    rememberFormattedHistoryTime(epochMillis) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

@Composable
fun rememberHistoryTime(epochMillis: Long?): String =
    rememberFormattedHistoryTime(epochMillis) { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }

@Composable
fun rememberHistoryDateTime(epochMillis: Long?): String =
    rememberFormattedHistoryTime(epochMillis) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
    }

@Composable
private fun rememberFormattedHistoryTime(epochMillis: Long?, formatter: () -> DateTimeFormatter): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(epochMillis, locale) {
        if (epochMillis == null) ""
        else formatter().withLocale(locale).format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
    }
}
