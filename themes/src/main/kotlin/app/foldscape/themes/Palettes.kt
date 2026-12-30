package app.foldscape.themes

import app.foldscape.core.model.PaletteChoice
import app.foldscape.engine.core.Oklch
import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.Palette
import app.foldscape.engine.paper.SkyColors

/** Seasons as the palettes see them. */
enum class Season { SPRING, SUMMER, MONSOON, AUTUMN, WINTER }

/**
 * Colour stories.
 *
 * Every palette starts from [summer]. A theme then swaps the inks that make it a place, and a
 * season swaps the ones that make it a time of year.
 */
internal object Palettes {
    /**
     * @param base palette id from the theme manifest
     * @param materialSeed wallpaper-independent accent from the system, used by [PaletteChoice.MATERIAL]
     */
    fun resolve(
        base: String,
        choice: PaletteChoice,
        season: Season,
        materialSeed: Int,
    ): Palette =
        when (choice) {
            PaletteChoice.SEASONAL -> seasonal(base, season)
            PaletteChoice.SPRING -> seasonal(base, Season.SPRING)
            PaletteChoice.SUMMER -> seasonal(base, Season.SUMMER)
            PaletteChoice.MONSOON -> seasonal(base, Season.MONSOON)
            PaletteChoice.AUTUMN -> seasonal(base, Season.AUTUMN)
            PaletteChoice.WINTER -> seasonal(base, Season.WINTER)
            PaletteChoice.KRAFT -> monochrome(seasonal(base, Season.SUMMER), KRAFT, strength = 0.9f)
            PaletteChoice.MATERIAL -> monochrome(seasonal(base, Season.SUMMER), materialSeed, strength = 0.86f)
        }

    private fun seasonal(
        base: String,
        season: Season,
    ): Palette =
        when (base) {
            "valley" -> valley(season)
            "harbor" -> harbor(season)
            "canyon" -> canyon(season)
            else -> PlacePalettes.find(base, season) ?: throw IllegalArgumentException("unknown palette \"$base\"")
        }

    /** Pulls every colour towards the hue of [seed] while keeping its lightness. */
    private fun monochrome(
        palette: Palette,
        seed: Int,
        strength: Float,
    ): Palette {
        val target = Oklch.from(seed)
        val chroma = target.chroma.coerceIn(0.03f, 0.13f)
        return palette.map { color ->
            val source = Oklch.from(color)
            // Mid-tones carry the most colour. Near-white and near-black stay calm.
            val room = 1f - (2f * source.lightness - 1f).let { it * it }
            val tinted = Oklch(source.lightness, chroma * (0.25f + 0.75f * room), target.hue).toRgb()
            app.foldscape.engine.core.Colors
                .mix(color, tinted, strength)
        }
    }

    /** Light and dark keep their order, but gather around the lightness of [color]. */
    fun toned(
        palette: Palette,
        color: Int,
    ): Palette {
        val target = Oklch.from(color)
        // Near white and near black there is less room on one side.
        val middle = target.lightness.coerceIn(0.27f, 0.90f)
        return palette
            .map {
                val lightness = middle + (Oklch.from(it).lightness - TONED_MIDDLE) * TONED_RANGE
                Oklch(lightness.coerceIn(0.1f, 0.99f), target.chroma, target.hue).toRgb()
            }
            // The clock has to stand out from all of it.
            .with(Ink.CLOCK to palette[Ink.CLOCK], Ink.DARK to Oklch(0.32f, target.chroma * 0.5f, target.hue).toRgb())
    }

    fun valley(season: Season): Palette =
        when (season) {
            Season.SUMMER -> {
                summer
            }

            Season.SPRING -> {
                summer.with(
                    Ink.HILL_1 to rgb(0xB4C29A),
                    Ink.HILL_2 to rgb(0x93AE82),
                    Ink.HILL_3 to rgb(0x708F6E),
                    Ink.HILL_4 to rgb(0x4F755E),
                    Ink.GROUND to rgb(0x375A4B),
                    Ink.LEAF_1 to rgb(0x7E9C6B),
                    Ink.LEAF_2 to rgb(0xA9B97F),
                    Ink.LEAF_3 to rgb(0xD3A9AC),
                    Ink.PINE to rgb(0x3F6A5A),
                    Ink.ACCENT_2 to rgb(0xE6D9B8),
                )
            }

            // Everything drinks: deep saturated greens, wet rock and water heavy with silt.
            Season.MONSOON -> {
                summer.with(
                    Ink.RANGE_FAR to rgb(0x9DB3B8),
                    Ink.RANGE to rgb(0x668C8C),
                    Ink.RANGE_SHADE to rgb(0x466F6E),
                    Ink.SNOWCAP to rgb(0x8FA9A2),
                    Ink.HILL_1 to rgb(0x8FB07A),
                    Ink.HILL_2 to rgb(0x5F9160),
                    Ink.HILL_3 to rgb(0x3F754F),
                    Ink.HILL_4 to rgb(0x2B5D45),
                    Ink.GROUND to rgb(0x1D4236),
                    Ink.LEAF_1 to rgb(0x3E7648),
                    Ink.LEAF_2 to rgb(0x6F9B4E),
                    Ink.LEAF_3 to rgb(0x8DA653),
                    Ink.PINE to rgb(0x24564A),
                    Ink.TRUNK to rgb(0x4A3B33),
                    Ink.WATER_1 to rgb(0xA9BBB0),
                    Ink.WATER_2 to rgb(0x7E9A8E),
                    Ink.WATER_3 to rgb(0x56776E),
                    Ink.ROAD to rgb(0x4A5359),
                )
            }

            Season.AUTUMN -> {
                summer.with(
                    Ink.RANGE_FAR to rgb(0xB9C0C6),
                    Ink.RANGE to rgb(0x8E9BA8),
                    Ink.RANGE_SHADE to rgb(0x6D7C8C),
                    Ink.HILL_1 to rgb(0xC2AF86),
                    Ink.HILL_2 to rgb(0xA58E63),
                    Ink.HILL_3 to rgb(0x7F6F50),
                    Ink.HILL_4 to rgb(0x5C5543),
                    Ink.GROUND to rgb(0x403F36),
                    Ink.LEAF_1 to rgb(0xA8683D),
                    Ink.LEAF_2 to rgb(0xC29450),
                    Ink.LEAF_3 to rgb(0x8A4633),
                    Ink.PINE to rgb(0x3E5850),
                    Ink.WATER_1 to rgb(0xA9BDC1),
                    Ink.WATER_2 to rgb(0x7E9AA3),
                    Ink.WATER_3 to rgb(0x557583),
                )
            }

            Season.WINTER -> {
                summer.with(
                    Ink.RANGE_FAR to rgb(0xC3CED7),
                    Ink.RANGE to rgb(0x93A6B6),
                    Ink.RANGE_SHADE to rgb(0x74899C),
                    Ink.HILL_1 to rgb(0xE7ECEF),
                    Ink.HILL_2 to rgb(0xD5DEE5),
                    Ink.HILL_3 to rgb(0xBDCAD5),
                    Ink.HILL_4 to rgb(0x9DB0BF),
                    Ink.GROUND to rgb(0x7C93A5),
                    Ink.LEAF_1 to rgb(0xC6D1D9),
                    Ink.LEAF_2 to rgb(0xDCE4E9),
                    Ink.LEAF_3 to rgb(0xA9B9C5),
                    Ink.PINE to rgb(0x55706F),
                    Ink.ROOF to rgb(0xD9E1E7),
                    Ink.WATER_1 to rgb(0xB7C8D1),
                    Ink.WATER_2 to rgb(0x90A9B8),
                    Ink.WATER_3 to rgb(0x6B889B),
                )
            }
        }

    private fun harbor(season: Season): Palette {
        val coast =
            valley(season).with(
                Ink.WATER_1 to rgb(0xA3C2C5),
                Ink.WATER_2 to rgb(0x6A9AA3),
                Ink.WATER_3 to rgb(0x3D7080),
                Ink.WOOD to rgb(0x8A7663),
                Ink.ACCENT_1 to rgb(0x9A4438),
                Ink.ACCENT_3 to rgb(0x35546B),
                Ink.WALL to rgb(0xEDE8DC),
            )
        return if (season == Season.WINTER) coast.with(Ink.WATER_1 to rgb(0xB3C6CC), Ink.WATER_2 to rgb(0x829FAC)) else coast
    }

    private fun canyon(season: Season): Palette {
        val desert =
            summer.with(
                Ink.RANGE_FAR to rgb(0xD9B9A6),
                Ink.RANGE to rgb(0xBC8166),
                Ink.RANGE_SHADE to rgb(0x965F4E),
                Ink.HILL_1 to rgb(0xD8B08A),
                Ink.HILL_2 to rgb(0xC48F69),
                Ink.HILL_3 to rgb(0xA46D50),
                Ink.HILL_4 to rgb(0x7E5044),
                Ink.GROUND to rgb(0x573A37),
                Ink.LEAF_1 to rgb(0x6E8465),
                Ink.LEAF_2 to rgb(0xA0A67B),
                Ink.LEAF_3 to rgb(0xC9A262),
                Ink.PINE to rgb(0x4F6F59),
                Ink.WOOD to rgb(0xA98660),
                Ink.WALL to rgb(0xE4D1B8),
                Ink.ROAD to rgb(0x66585A),
                Ink.ACCENT_1 to rgb(0x9A4236),
                Ink.ACCENT_2 to rgb(0xCFA567),
                Ink.ACCENT_3 to rgb(0x3E686C),
            )
        return when (season) {
            Season.SUMMER -> {
                desert
            }

            Season.SPRING -> {
                desert.with(Ink.LEAF_1 to rgb(0x7D9669), Ink.HILL_2 to rgb(0xC99B79), Ink.LEAF_3 to rgb(0xD3A9AC))
            }

            Season.MONSOON -> {
                desert.with(
                    Ink.HILL_1 to rgb(0xC7A17C),
                    Ink.HILL_2 to rgb(0xA97C5B),
                    Ink.HILL_3 to rgb(0x7F6A4D),
                    Ink.HILL_4 to rgb(0x5E5A45),
                    Ink.GROUND to rgb(0x43433A),
                    Ink.LEAF_1 to rgb(0x6B9160),
                    Ink.LEAF_2 to rgb(0x8FA865),
                    Ink.PINE to rgb(0x44724F),
                    Ink.RANGE to rgb(0xA66E58),
                    Ink.RANGE_SHADE to rgb(0x7E5045),
                )
            }

            Season.AUTUMN -> {
                desert.with(Ink.HILL_1 to rgb(0xCB9C70), Ink.HILL_3 to rgb(0x93593F), Ink.HILL_4 to rgb(0x6F443A))
            }

            Season.WINTER -> {
                desert.with(
                    Ink.HILL_1 to rgb(0xE3D2C6),
                    Ink.HILL_2 to rgb(0xCDB0A0),
                    Ink.HILL_3 to rgb(0xA98577),
                    Ink.HILL_4 to rgb(0x82655D),
                    Ink.RANGE to rgb(0xAF8475),
                    Ink.RANGE_FAR to rgb(0xD2C0B9),
                )
            }
        }
    }

    private const val TONED_MIDDLE = 0.76f
    private const val TONED_RANGE = 0.42f
    private val KRAFT = rgb(0xA98256)

    /** Greyed, closely related tones. Nothing here is a pure hue, which keeps the scene calm. */
    private val summer =
        palette(
            day = SkyColors(rgb(0x6E9FC0), rgb(0xA9C8D6), rgb(0xE9EDE6), rgb(0xDCE8E8)),
            dawn = SkyColors(rgb(0x67789F), rgb(0xC79CA2), rgb(0xF2D6BD), rgb(0xF6DEC4)),
            dusk = SkyColors(rgb(0x3D3F6B), rgb(0xA5656F), rgb(0xEDB184), rgb(0xF3C495)),
            night = SkyColors(rgb(0x0A1124), rgb(0x142340), rgb(0x2C4463), rgb(0x3A5474)),
            Ink.CLOUD to rgb(0xF8F9F7),
            Ink.CLOUD_SHADE to rgb(0xC9D6DD),
            Ink.SUN to rgb(0xFFF3D2),
            Ink.SUN_RIM to rgb(0xFFE0A0),
            Ink.SUN_GLOW to rgb(0x6B5836),
            Ink.MOON to rgb(0xF0EBDC),
            Ink.MOON_DARK to rgb(0x2B3C5A),
            Ink.RANGE_FAR to rgb(0xA9BECB),
            Ink.RANGE to rgb(0x7A98AC),
            Ink.RANGE_SHADE to rgb(0x5D7D93),
            Ink.SNOWCAP to rgb(0xF1F4F5),
            Ink.HILL_1 to rgb(0xA5B592),
            Ink.HILL_2 to rgb(0x819B79),
            Ink.HILL_3 to rgb(0x5F8068),
            Ink.HILL_4 to rgb(0x426757),
            Ink.GROUND to rgb(0x2B4C42),
            Ink.LEAF_1 to rgb(0x5A7F59),
            Ink.LEAF_2 to rgb(0x86995E),
            Ink.LEAF_3 to rgb(0x9C9A5C),
            Ink.PINE to rgb(0x33584E),
            Ink.TRUNK to rgb(0x5B493D),
            Ink.WATER_1 to rgb(0xA6C4CC),
            Ink.WATER_2 to rgb(0x769FAF),
            Ink.WATER_3 to rgb(0x4C7A90),
            Ink.FOAM to rgb(0xE6EEEE),
            Ink.WALL to rgb(0xE7E0D1),
            Ink.ROOF to rgb(0x7B5A50),
            Ink.WOOD to rgb(0x8B735B),
            Ink.ROAD to rgb(0x586068),
            Ink.ACCENT_1 to rgb(0x8F4A42),
            Ink.ACCENT_2 to rgb(0xC6A468),
            Ink.ACCENT_3 to rgb(0x3E5C73),
            Ink.SKIN to rgb(0xB48768),
            Ink.DARK to rgb(0x2C333C),
            Ink.TINT to rgb(0x28323B),
            Ink.MIST to rgb(0xE9EDE6),
            Ink.GLASS to rgb(0x5E7885),
            Ink.GLOW to rgb(0x7A5228),
            Ink.BEAM to rgb(0x7D7558),
            Ink.EMBER to rgb(0x7A2418),
            Ink.CLOCK to rgb(0xFBF8F0),
        )

    private fun palette(
        day: SkyColors,
        dawn: SkyColors,
        dusk: SkyColors,
        night: SkyColors,
        vararg inks: Pair<Ink, Int>,
    ): Palette {
        val byInk = inks.toMap()
        val colors = IntArray(Ink.COUNT) { requireNotNull(byInk[Ink.entries[it]]) { "missing ${Ink.entries[it]}" } }
        return Palette(colors, day, dawn, dusk, night)
    }

    fun rgb(hex: Int) = (0xFF shl 24) or hex
}
