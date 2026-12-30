package app.foldscape.engine.paper

/** Three vertical sky colours and the colour of the paper rings around the sun or moon. */
class SkyColors(
    val top: Int,
    val middle: Int,
    val low: Int,
    val halo: Int,
)

/** The colour story of a theme: one daylight colour per ink (except [Ink.MIST]) and the sky at four moments. */
class Palette(
    private val inks: IntArray,
    val day: SkyColors,
    val dawn: SkyColors,
    val dusk: SkyColors,
    val night: SkyColors,
) {
    init {
        require(inks.size == Ink.COUNT) { "a palette needs exactly ${Ink.COUNT} inks" }
    }

    operator fun get(ink: Ink): Int = inks[ink.ordinal]

    /** Returns a palette with every colour passed through [transform]. */
    fun map(transform: (Int) -> Int): Palette {
        fun sky(colors: SkyColors) = SkyColors(transform(colors.top), transform(colors.middle), transform(colors.low), transform(colors.halo))
        return Palette(IntArray(inks.size) { transform(inks[it]) }, sky(day), sky(dawn), sky(dusk), sky(night))
    }

    /** Returns a palette with some inks replaced. */
    fun with(vararg changes: Pair<Ink, Int>): Palette {
        val copy = inks.copyOf()
        for ((ink, color) in changes) copy[ink.ordinal] = color
        return Palette(copy, day, dawn, dusk, night)
    }
}
