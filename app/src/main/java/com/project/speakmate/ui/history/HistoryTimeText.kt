package com.project.speakmate.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun rememberHistoryDate(epochMillis: Long?): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(epochMillis, locale) {
        if (epochMillis == null) "" else DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
            .format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
    }
}

@Composable
fun rememberHistoryDateGroupLabel(epochMillis: Long?): String {
    if (epochMillis == null) return ""
    val locale = LocalConfiguration.current.locales[0]
    val todayLabel = stringResource(R.string.history_today)
    val yesterdayLabel = stringResource(R.string.history_yesterday)
    return remember(epochMillis, locale, todayLabel, yesterdayLabel) {
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        val today = LocalDate.now(zone)
        when (date) {
            today -> todayLabel
            today.minusDays(1) -> yesterdayLabel
            else ->
                DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                    .withLocale(locale)
                    .format(date)
                    .uppercase(locale)
        }
    }
}

@Composable
fun rememberHistoryTime(epochMillis: Long?): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(epochMillis, locale) {
        if (epochMillis == null) "" else DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
            .format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
    }
}

@Composable
fun rememberHistoryDateTime(epochMillis: Long?): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(epochMillis, locale) {
        if (epochMillis == null) "" else DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)
            .format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
    }
}
