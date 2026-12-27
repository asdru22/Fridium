package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.ecs.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Server side: what an entity does about the hits it deals and takes, beyond stats; {@link io.github.asdru22.fridium.combat.HitResolver}
 * runs them. They have two sources: what a hero wears ({@link io.github.asdru22.fridium.stats.Loadout}), replaced whole
 * when its equipment changes, and whatever gives some for a while, such as an effect or a totem, which adds and removes
 * its own under a key without touching the others.
 */
public final class PerksComponent implements Component {
    private List<Perk> worn;
    /**
     * Temporary perks by what gave them, in the order they were first added.
     */
    private final Map<Object, List<Perk>> temporary = new LinkedHashMap<>();
    /**
     * Every perk, made anew on each change, so a perk may add or remove some while they run.
     */
    private List<Perk> all;

    public PerksComponent(List<Perk> worn) {
        wear(worn);
    }

    /**
     * Every perk it has now: worn ones first, then temporary ones.
     */
    public List<Perk> all() {
        return all;
    }

    /**
     * Replaces the perks of what it wears; temporary ones stay.
     *
     * @return those it wore that are not among the new ones, to be told ({@link Perk#takenOff})
     */
    public List<Perk> wear(List<Perk> perks) {
        var gone = worn == null ? List.<Perk>of() : worn.stream().filter(perk -> !perks.contains(perk)).toList();
        worn = List.copyOf(perks);
        collect();
        return gone;
    }

    /**
     * Adds {@code perks} until {@link #remove} is called with the same {@code key}. Perks already held under that key
     * are replaced.
     */
    public void add(Object key, Perk... perks) {
        temporary.put(key, List.of(perks));
        collect();
    }

    /**
     * Takes away the temporary perks added under {@code key}, if there are any.
     */
    public void remove(Object key) {
        if (temporary.remove(key) != null) collect();
    }

    private void collect() {
        var perks = new ArrayList<>(worn);
        temporary.values().forEach(perks::addAll);
        all = List.copyOf(perks);
    }
}
