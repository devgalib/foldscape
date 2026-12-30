package app.foldscape.engine.paper.actor

import app.foldscape.engine.paper.film.Film
import app.foldscape.engine.paper.scene.Rig
import app.foldscape.engine.theme.ActorSpec
import app.foldscape.engine.theme.Behavior
import app.foldscape.engine.theme.ControlTable

/** Maps the behaviours named in manifests to their implementations. */
internal object ActorFactory {
    fun create(
        spec: ActorSpec,
        controls: ControlTable,
        rig: (String) -> Rig,
        films: (String) -> Film,
    ): Actor {
        val rigs = spec.art.map(rig)
        require(rigs.size >= minimumArt(spec.behavior)) { "actor ${spec.id} needs more art" }
        return when (spec.behavior) {
            Behavior.TRAFFIC -> Traffic(spec, rigs, controls)
            Behavior.WALKER -> Walkers(spec, rigs, controls)
            Behavior.FLOCK -> Flock(spec, rigs, controls)
            Behavior.BOAT -> Drifters(spec, rigs, controls, roll = 0.045f)
            Behavior.FLOATER -> Drifters(spec, rigs, controls, roll = 0.02f, fairWeather = true)
            Behavior.LEAPER -> Leapers(spec, rigs, controls)
            Behavior.ROTOR -> Rotor(spec, rigs, controls)
            Behavior.BEACON -> Beacon(spec, rigs, controls)
            Behavior.TRAIN -> Train(spec, rigs, controls)
            Behavior.CASCADE -> Cascade(spec, rigs, controls)
            Behavior.FILM -> Performer(spec, films(requireNotNull(spec.film).file), controls)
        }
    }

    private fun minimumArt(behavior: Behavior) =
        when (behavior) {
            Behavior.FILM -> 0
            Behavior.BEACON -> 2
            Behavior.TRAIN -> 2
            Behavior.CASCADE -> 3
            else -> 1
        }
}
