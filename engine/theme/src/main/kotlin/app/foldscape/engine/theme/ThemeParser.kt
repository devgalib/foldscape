package app.foldscape.engine.theme

import kotlinx.serialization.json.Json

/** Thrown when a manifest is well-formed JSON but not a usable theme. */
class InvalidThemeException(
    message: String,
) : IllegalArgumentException(message)

/** Reads and validates manifests, so that the engine can trust everything it is handed. */
object ThemeParser {
    private val json =
        Json {
            ignoreUnknownKeys = false
            classDiscriminator = "type"
        }

    fun parse(text: String): ThemeManifest = json.decodeFromString<ThemeManifest>(text).also(::validate)

    private fun validate(theme: ThemeManifest) {
        check(theme.schema == ThemeManifest.SCHEMA_VERSION) { "unsupported schema ${theme.schema}" }
        check(theme.layers.isNotEmpty()) { "a theme needs at least one layer" }
        requireUnique("layer", theme.layers.map { it.id })
        requireUnique("actor", theme.actors.map { it.id })

        val layerIds = theme.layers.mapTo(HashSet()) { it.id }
        for (layer in theme.layers) {
            check(layer.depth in 0f..1.5f) { "layer ${layer.id}: depth must be in 0..1.5" }
            check(layer.period > 0f) { "layer ${layer.id}: period must be positive" }
        }
        for (actor in theme.actors) {
            check(actor.layer in layerIds) { "actor ${actor.id}: unknown layer ${actor.layer}" }
            check((actor.behavior == Behavior.FILM) == (actor.film != null)) { "actor ${actor.id}: film and behaviour do not match" }
            actor.film?.let { requireUnique("tint of ${actor.id}", it.tints.map(TintSpec::id)) }
            requireUnique("control of ${actor.id}", actor.controls.map { it.id.key })
            for (control in actor.controls) {
                val where = "actor ${actor.id}, control ${control.id.key}"
                check(control.kind == ControlKind.TOGGLE || control.min < control.max) { "$where: empty range" }
                check(control.default in control.min..control.max) { "$where: default outside its range" }
            }
        }
    }

    private fun requireUnique(
        what: String,
        ids: List<String>,
    ) {
        val seen = HashSet<String>()
        for (id in ids) check(seen.add(id)) { "duplicate $what id \"$id\"" }
    }

    private inline fun check(
        condition: Boolean,
        message: () -> String,
    ) {
        if (!condition) throw InvalidThemeException(message())
    }
}
