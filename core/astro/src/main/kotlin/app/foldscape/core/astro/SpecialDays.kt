package app.foldscape.core.astro

import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

/** Days that the wallpaper celebrates. */
enum class SpecialDay { EID, NEW_YEAR }

/** Knows the calendar of [SpecialDay]s. Works without a connection. */
object SpecialDays {
    private const val RAMADAN = 9
    private const val SHAWWAL = 10
    private const val DHU_AL_HIJJAH = 12
    private val DUSK: LocalTime = LocalTime.of(17, 0)
    private val DAWN: LocalTime = LocalTime.of(6, 0)

    fun at(now: LocalDateTime): SpecialDay? =
        when {
            isNewYear(now) -> SpecialDay.NEW_YEAR
            isEid(now.toLocalDate()) -> SpecialDay.EID
            else -> null
        }

    /** The first quarter of an hour of a new year, when the sky is at its fullest. */
    fun isMidnight(now: LocalDateTime): Boolean = now.dayOfYear == 1 && now.hour == 0 && now.minute < 15

    /** The next first day of [day], today included. For Eid this is the date of the calculated calendar. */
    fun next(
        day: SpecialDay,
        from: LocalDate,
    ): LocalDate? =
        when (day) {
            SpecialDay.NEW_YEAR -> LocalDate.of(from.year, 12, 31)
            SpecialDay.EID -> (0L..ChronoUnit.YEARS.duration.toDays()).map(from::plusDays).firstOrNull { islamic(it) in FIRST_DAYS }
        }

    /** From dusk on New Year's Eve until dawn after New Year's Day. */
    private fun isNewYear(now: LocalDateTime): Boolean =
        when (now.dayOfYear) {
            1 -> true
            2 -> now.toLocalTime() < DAWN
            else -> now.monthValue == 12 && now.dayOfMonth == 31 && now.toLocalTime() >= DUSK
        }

    /**
     * Both Eids, from the eve on.
     *
     * The calendar is the calculated one of Umm al-Qura. Where the new moon is awaited by eye, the
     * feast often starts a day later, so each window stays open for one day more.
     */
    private fun isEid(date: LocalDate): Boolean {
        val (month, day) = islamic(date) ?: return false
        return when (month) {
            RAMADAN -> islamic(date.plusDays(1)) == SHAWWAL to 1
            SHAWWAL -> day <= 4
            DHU_AL_HIJJAH -> day in 9..13
            else -> false
        }
    }

    private val FIRST_DAYS = setOf(SHAWWAL to 1, DHU_AL_HIJJAH to 10)

    /** Month and day, or null far outside the years that the tables cover. */
    private fun islamic(date: LocalDate): Pair<Int, Int>? =
        try {
            HijrahDate.from(date).let { it[ChronoField.MONTH_OF_YEAR] to it[ChronoField.DAY_OF_MONTH] }
        } catch (_: DateTimeException) {
            null
        }
}
