package app.foldscape.themes

import app.foldscape.engine.paper.Ink
import app.foldscape.engine.paper.Palette
import app.foldscape.engine.paper.SkyColors
import app.foldscape.themes.Palettes.rgb

/**
 * Colours of real places.
 *
 * Each starts from the valley palette of the same season, because grass and trees turn the same way
 * almost everywhere, and then takes on the building materials, rock and water of the place itself.
 */
internal object PlacePalettes {
    /** @return null when [base] is not a real place. */
    fun find(
        base: String,
        season: Season,
    ): Palette? =
        when (base) {
            "alps" -> alps(season)
            "fuji" -> fuji(season)
            "santorini" -> santorini(season)
            "taj" -> taj(season)
            "gulf" -> gulf(season)
            else -> null
        }

    /** Grey limestone, turquoise meltwater, sun-browned timber and the greenest meadows in Europe. */
    private fun alps(season: Season): Palette {
        val base =
            Palettes.valley(season).with(
                Ink.RANGE_FAR to rgb(0xA8BDCB),
                Ink.RANGE to rgb(0x98A09F),
                Ink.RANGE_SHADE to rgb(0x6A7779),
                Ink.WALL to rgb(0xEFEAE0),
                Ink.WOOD to rgb(0x7C5236),
                Ink.ROOF to rgb(0x6B5A50),
                Ink.WATER_1 to rgb(0xB9D3CF),
                Ink.WATER_2 to rgb(0x8FB9B7),
                Ink.WATER_3 to rgb(0x5F9497),
                Ink.ACCENT_1 to rgb(0xA83F35),
                Ink.ACCENT_2 to rgb(0xD9B65A),
                Ink.ACCENT_3 to rgb(0x3E5C73),
                Ink.TRUNK to rgb(0x6A4F3D),
                Ink.FOAM to rgb(0xF3F7F7),
            )
        return when (season) {
            Season.SPRING, Season.SUMMER -> {
                base.with(
                    Ink.HILL_1 to rgb(0x9DB56F),
                    Ink.HILL_2 to rgb(0x7BA05A),
                    Ink.HILL_3 to rgb(0x5B8650),
                    Ink.HILL_4 to rgb(0x426E4A),
                    Ink.GROUND to rgb(0x2B4F3B),
                )
            }

            Season.WINTER -> {
                base.with(Ink.ROOF to rgb(0xDDE4E9))
            }

            // Wet limestone darkens towards slate blue, and the meadows glow against it.
            Season.MONSOON -> {
                base.with(
                    Ink.RANGE_FAR to rgb(0x8FAAB8),
                    Ink.RANGE to rgb(0x7F949C),
                    Ink.RANGE_SHADE to rgb(0x52676F),
                    Ink.HILL_1 to rgb(0x8DB268),
                    Ink.HILL_2 to rgb(0x669A55),
                    Ink.HILL_3 to rgb(0x47804C),
                    Ink.HILL_4 to rgb(0x346847),
                )
            }

            Season.AUTUMN -> {
                base
            }
        }
    }

    /** Coral stone, gypsum and dust: a town in the colour of the ground it stands on, under a sky bleached by heat. */
    private fun gulf(season: Season): Palette {
        val base =
            Palettes
                .valley(if (season == Season.WINTER || season == Season.AUTUMN) Season.SUMMER else season)
                .with(
                    Ink.WALL to rgb(0xCDBB9C),
                    Ink.RANGE_SHADE to rgb(0x7D6A58),
                    Ink.RANGE to rgb(0xB59F86),
                    Ink.RANGE_FAR to rgb(0xCDBFAE),
                    Ink.HILL_1 to rgb(0xD6BF9C),
                    Ink.HILL_2 to rgb(0xC8AC86),
                    Ink.HILL_3 to rgb(0x8B8A66),
                    Ink.HILL_4 to rgb(0x6A6F52),
                    Ink.LEAF_1 to rgb(0x67784F),
                    Ink.LEAF_2 to rgb(0x8A8F5F),
                    Ink.LEAF_3 to rgb(0xA8566A),
                    Ink.PINE to rgb(0x4A6148),
                    Ink.TRUNK to rgb(0x6B5644),
                    Ink.WOOD to rgb(0x7A5D45),
                    Ink.ROOF to rgb(0x9C6347),
                    Ink.ACCENT_2 to rgb(0xB9975C),
                )
        return Palette(
            inks = IntArray(Ink.COUNT) { base[Ink.entries[it]] },
            day = SkyColors(rgb(0x7FA3B4), rgb(0xB5C8C8), rgb(0xEBE0CB), rgb(0xE6E4D6)),
            dawn = base.dawn,
            dusk = SkyColors(rgb(0x43466F), rgb(0xA96C6C), rgb(0xEDB98C), rgb(0xF3C99C)),
            night = base.night,
        )
    }

    /** Vermilion and plaster, grey tile, and cherry trees that are pink, green, crimson or bare. */
    private fun fuji(season: Season): Palette {
        val base =
            Palettes.valley(season).with(
                Ink.RANGE_FAR to rgb(0xA9BACB),
                Ink.RANGE to rgb(0x6F8AA5),
                Ink.RANGE_SHADE to rgb(0x7F8A8E),
                Ink.WALL to rgb(0xF0EADC),
                Ink.ROOF to rgb(0x5D686D),
                Ink.WOOD to rgb(0x7D6552),
                Ink.TRUNK to rgb(0x4E3D35),
                Ink.ACCENT_1 to rgb(0xB9432E),
                Ink.ACCENT_2 to rgb(0xB79A5E),
                Ink.ACCENT_3 to rgb(0x3F6690),
                Ink.PINE to rgb(0x3A5F4B),
            )
        return when (season) {
            Season.SPRING -> {
                base.with(Ink.LEAF_3 to rgb(0xE3B3BC), Ink.ACCENT_2 to rgb(0xC9AE72))
            }

            Season.SUMMER, Season.MONSOON -> {
                base.with(Ink.LEAF_3 to rgb(0x7C9C5B))
            }

            Season.AUTUMN -> {
                base.with(
                    Ink.LEAF_3 to rgb(0x97493A),
                    Ink.LEAF_2 to rgb(0xB98B4C),
                    Ink.HILL_1 to rgb(0xB5AE80),
                    Ink.HILL_2 to rgb(0x98986C),
                    Ink.HILL_3 to rgb(0x747D59),
                    Ink.HILL_4 to rgb(0x525F48),
                    Ink.GROUND to rgb(0x38453A),
                )
            }

            Season.WINTER -> {
                base.with(Ink.LEAF_3 to rgb(0xD5DDE3), Ink.ROOF to rgb(0xC9D2D8))
            }
        }
    }

    /** Lime-washed walls, cobalt domes, a deep Aegean and burnt volcanic rock. The island is green only in spring. */
    private fun santorini(season: Season): Palette {
        val base =
            Palettes.valley(Season.SUMMER).with(
                Ink.RANGE_FAR to rgb(0x9DB4C6),
                Ink.RANGE to rgb(0x8A6A5C),
                Ink.RANGE_SHADE to rgb(0x5E4842),
                Ink.HILL_1 to rgb(0xC2A98B),
                Ink.HILL_2 to rgb(0xA58A70),
                Ink.HILL_3 to rgb(0x87705D),
                Ink.HILL_4 to rgb(0x6A574B),
                Ink.GROUND to rgb(0x483C37),
                Ink.LEAF_1 to rgb(0x7B8C66),
                Ink.LEAF_2 to rgb(0x9DA67A),
                Ink.LEAF_3 to rgb(0xB8447A),
                Ink.PINE to rgb(0x56704F),
                Ink.WATER_1 to rgb(0x7FB0CB),
                Ink.WATER_2 to rgb(0x3F81AC),
                Ink.WATER_3 to rgb(0x24608F),
                Ink.WALL to rgb(0xF4F1EA),
                Ink.ROOF to rgb(0x9A6A55),
                Ink.WOOD to rgb(0x8D7157),
                Ink.ROAD to rgb(0xCFC4B4),
                Ink.ACCENT_1 to rgb(0xB65A45),
                Ink.ACCENT_2 to rgb(0xD8B377),
                Ink.ACCENT_3 to rgb(0x2F66A6),
            )
        return when (season) {
            Season.SPRING -> {
                base.with(Ink.HILL_1 to rgb(0xB4B286), Ink.HILL_2 to rgb(0x93966B), Ink.HILL_3 to rgb(0x767A58), Ink.LEAF_1 to rgb(0x748F5C))
            }

            Season.AUTUMN -> {
                base.with(Ink.LEAF_2 to rgb(0xB59A5E), Ink.WATER_1 to rgb(0x86A9BB), Ink.WATER_2 to rgb(0x4C7D9B), Ink.WATER_3 to rgb(0x305D7C))
            }

            Season.MONSOON, Season.WINTER -> {
                base.with(
                    Ink.HILL_1 to rgb(0xAFA98B),
                    Ink.HILL_2 to rgb(0x8D8C6D),
                    Ink.HILL_3 to rgb(0x6F7259),
                    Ink.WATER_1 to rgb(0x8AA7B3),
                    Ink.WATER_2 to rgb(0x547C90),
                    Ink.WATER_3 to rgb(0x3A6074),
                )
            }

            Season.SUMMER -> {
                base
            }
        }
    }

    /** White Makrana marble, red Sikri sandstone, and the Yamuna: pale in the dry months, brown and full in the monsoon. */
    private fun taj(season: Season): Palette {
        val base =
            Palettes.valley(if (season == Season.WINTER || season == Season.AUTUMN) Season.SUMMER else season).with(
                Ink.RANGE_FAR to rgb(0xC3C2B4),
                Ink.RANGE to rgb(0xA9A691),
                Ink.RANGE_SHADE to rgb(0x8E8069),
                Ink.WALL to rgb(0xF1ECE2),
                Ink.ROOF to rgb(0xA6543F),
                Ink.WOOD to rgb(0x7A5B43),
                Ink.ROAD to rgb(0xC9B18D),
                Ink.WATER_1 to rgb(0xC4CDC3),
                Ink.WATER_2 to rgb(0x9DB0AA),
                Ink.WATER_3 to rgb(0x73908F),
                Ink.ACCENT_1 to rgb(0xAF5340),
                Ink.ACCENT_2 to rgb(0xD9A441),
                Ink.ACCENT_3 to rgb(0x2F6E73),
                Ink.LEAF_3 to rgb(0xC9553F),
                Ink.SKIN to rgb(0x9A6B4C),
            )
        return when (season) {
            Season.MONSOON -> {
                base.with(Ink.WATER_1 to rgb(0xB8AD93), Ink.WATER_2 to rgb(0x9A8D72), Ink.WATER_3 to rgb(0x786E5A), Ink.ROAD to rgb(0x8F7B60))
            }

            Season.SPRING -> {
                base
            }

            // The plains dry to straw before the rains and stay pale through the cool, hazy winter.
            Season.SUMMER, Season.AUTUMN, Season.WINTER -> {
                base.with(
                    Ink.HILL_1 to rgb(0xC6BB8C),
                    Ink.HILL_2 to rgb(0xA8A874),
                    Ink.HILL_3 to rgb(0x7F8E60),
                    Ink.HILL_4 to rgb(0x5A7350),
                    Ink.GROUND to rgb(0x3B5341),
                    Ink.LEAF_1 to rgb(0x607F50),
                    Ink.LEAF_2 to rgb(0x92985A),
                    Ink.PINE to rgb(0x45684A),
                )
            }
        }
    }
}
