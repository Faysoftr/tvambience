package com.faysoft.tvambience.data.repository

import com.faysoft.tvambience.data.model.AmbienceCatalog
import com.faysoft.tvambience.data.model.AmbienceCategory
import java.util.Calendar

object SeasonalVisibilityFilter {

    fun parseMonthDayCode(monthDay: String?): Int? {
        if (monthDay.isNullOrBlank()) return null
        val parts = monthDay.trim().split("-")
        if (parts.size != 2) return null
        val month = parts[0].toIntOrNull() ?: return null
        val day = parts[1].toIntOrNull() ?: return null
        if (month !in 1..12 || day !in 1..31) return null
        return month * 100 + day
    }

    fun isVisibleOn(category: AmbienceCategory, month: Int, dayOfMonth: Int): Boolean {
        val from = parseMonthDayCode(category.visibleFromMonthDay) ?: return true
        val until = parseMonthDayCode(category.visibleUntilMonthDay) ?: return true
        if (month !in 1..12 || dayOfMonth !in 1..31) return true

        val current = month * 100 + dayOfMonth
        return if (from <= until) {
            current in from..until
        } else {
            current >= from || current <= until
        }
    }

    fun filterVisible(catalog: AmbienceCatalog, month: Int, dayOfMonth: Int): AmbienceCatalog =
        catalog.copy(
            categories = catalog.categories.filter { isVisibleOn(it, month, dayOfMonth) }
        )

    fun filterVisibleToday(catalog: AmbienceCatalog): AmbienceCatalog {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return filterVisible(catalog, month, day)
    }
}
