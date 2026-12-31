package io.github.asdru22.fridium.content.totems;

import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.AreaShape;
import io.github.asdru22.fridium.physics.ReachShape;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.HashMap;
import java.util.Map;

/**
 * A kind of totem: something a hero plants that stands still, acts on its own every {@code period} seconds and has
 * health that wears down to nothing over {@code lifetime} seconds, sooner when it is hit. Data only, built into an
 * entity by {@link io.github.asdru22.fridium.combat.spawn.TotemSpawner}.
 *
 * @param id          name the server sends so clients find this def again, unique among totems; its name is the
 *                    bundle's {@code totem.<id>.name}
 * @param sprite      what clients draw it with
 * @param lifetime    seconds it stands if nothing hits it
 * @param period      seconds between two of its actions; the first comes one period after it is planted
 * @param reach       how far it reaches around its middle, its width shown on the floor
 * @param healthShare its health, as a share of its owner's max health when planted
 * @param area        how its reach is shown: a circle on the floor or a dome over it
 * @param action      what it does each period
 */
public record TotemDef(String id, SpriteRef sprite, float lifetime, float period, ReachShape reach,
                       double healthShare, AreaShape area, TotemAction action) {
    public TotemDef {
        if (lifetime <= 0 || period <= 0 || healthShare <= 0)
            throw new IllegalArgumentException(
                "Totem " + id + " needs a positive lifetime, period and health share");
    }

    /**
     * Starts a totem with {@code id}; it registers itself in {@link Totems} when its builder's
     * {@link TotemBuilder#register} is called, or not, for one-off totems in tests, with {@link TotemBuilder#build}.
     */
    public static TotemBuilder builder(String id) {
        return new TotemBuilder(id);
    }

    /**
     * The numbers of one that a hero with {@code stats} plants with {@code boost}: its action's, then {@code seconds} it
     * stands untouched, {@code radius} it reaches and {@code period} between actions. For the description of whatever
     * plants it.
     */
    public Map<String, Double> args(StatsComponent stats, TotemBoost boost) {
        var args = new HashMap<>(action.args(stats, boost));
        args.put("seconds", (double) boost.lifetime(this));
        args.put("radius", (double) boost.reach(this).width());
        args.put("period", (double) period);
        return args;
    }
}
