package com.zobaer53.zedmovies.data.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Tombol Play judul baru rilis kebuka sekian hari setelah tanggal rilisnya. */
const val ReleaseUnlockDelayDays = 2L

data class ReleaseDate(
    val fullDate: String = "",
    val year: String = "",
    /** Days since 1970-01-01, or null when the title has no known release date. */
    val epochDay: Long? = null
) {
    /** Hari terbukanya Play (tanggal rilis + [ReleaseUnlockDelayDays]), atau null kalau tanggal rilis gak diketahui. */
    private val unlockEpochDay: Long?
        get() = epochDay?.plus(ReleaseUnlockDelayDays)

    /**
     * Play kebuka kalau tanggal rilis sudah lewat [ReleaseUnlockDelayDays] hari. Judul tanpa tanggal
     * atau yang belum sampai hari itu dianggap belum rilis (Play terkunci).
     */
    val isReleased: Boolean
        get() {
            val unlock = unlockEpochDay ?: return false
            return unlock <= LocalDate.now().toEpochDay()
        }

    /** Tanggal rilis sudah lewat, tapi Play masih terkunci (masa tunggu). */
    val isInUnlockWait: Boolean
        get() {
            val release = epochDay ?: return false
            return release <= LocalDate.now().toEpochDay() && !isReleased
        }

    /** Tanggal Play kebuka, siap ditampilkan. Kosong kalau tanggal rilis gak diketahui. */
    val unlockDate: String
        get() {
            val unlock = unlockEpochDay ?: return ""
            return LocalDate.ofEpochDay(unlock).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
        }
}
