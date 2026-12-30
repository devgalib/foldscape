package app.foldscape.themes

/** Chooses the scene of the day. The same day always gives the same scene, and no scene comes twice in a row. */
object DailyScene {
    /** @param day days since 1970 */
    fun of(
        ids: List<String>,
        day: Long,
    ): String {
        // A stride without a common factor visits every scene once before it starts again,
        // and keeps neighbours in the list, which look alike, apart.
        val stride = (ids.size * 2 / 5 + 1..ids.size).firstOrNull { gcd(it, ids.size) == 1 } ?: 1
        return ids[Math.floorMod(day * stride, ids.size.toLong()).toInt()]
    }

    private tailrec fun gcd(
        a: Int,
        b: Int,
    ): Int = if (b == 0) a else gcd(b, a % b)
}
