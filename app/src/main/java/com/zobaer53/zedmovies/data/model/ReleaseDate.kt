package com.zobaer53.zedmovies.data.model

import java.time.LocalDate

data class ReleaseDate(
    val fullDate: String = "",
    val year: String = "",
    /** Days since 1970-01-01, or null when the title has no known release date. */
    val epochDay: Long? = null
) {
    /** A title with no date, or a date still ahead of today, counts as not released yet. */
    val isReleased: Boolean
        get() = epochDay != null && epochDay <= LocalDate.now().toEpochDay()
}
