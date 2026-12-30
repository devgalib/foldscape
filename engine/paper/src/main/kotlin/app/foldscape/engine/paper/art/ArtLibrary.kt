package app.foldscape.engine.paper.art

/** Artwork by id. Themes only ever refer to art through this. */
class ArtLibrary(
    cutouts: List<Cutout>,
) {
    private val byId: Map<String, Cutout> = cutouts.associateBy { it.id }

    init {
        require(byId.size == cutouts.size) { "duplicate cutout ids" }
    }

    operator fun get(id: String): Cutout = requireNotNull(byId[id]) { "unknown art \"$id\"" }

    operator fun contains(id: String): Boolean = id in byId

    /** Returns a library where [replacements] take precedence over art with the same id. */
    fun with(replacements: List<Cutout>): ArtLibrary = ArtLibrary((byId + replacements.associateBy { it.id }).values.toList())

    /** [ids] plus everything attached to them, however deeply nested. */
    fun closure(ids: Iterable<String>): List<Cutout> {
        val found = LinkedHashMap<String, Cutout>()

        fun visit(id: String) {
            if (id in found) return
            val cutout = get(id)
            found[id] = cutout
            for (root in cutout.parts) {
                var part: Part? = root
                while (part != null) {
                    visit(part.art)
                    part = part.child
                }
            }
        }
        ids.forEach(::visit)
        return found.values.toList()
    }
}
