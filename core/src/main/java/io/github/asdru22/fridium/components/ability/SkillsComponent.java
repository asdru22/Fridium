package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.skillTree.SkillTree;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Server side: a player's skill points and unlocked skills. It belongs to the player, not to one hero: each new hero
 * of theirs gets this same instance and {@link #apply applies} it while it is being built, so skills survive death.
 */
public final class SkillsComponent implements Component {
    private final SkillTree tree;
    /**
     * Ids in unlock order.
     */
    private final Set<String> unlocked = new LinkedHashSet<>();
    private int points;

    public SkillsComponent(SkillTree tree, int points) {
        this.tree = tree;
        this.points = points;
    }

    public SkillTree tree() {
        return tree;
    }

    public int points() {
        return points;
    }

    /**
     * Ids in unlock order.
     */
    public Set<String> unlocked() {
        return Collections.unmodifiableSet(unlocked);
    }

    /**
     * Client side: replaces the state with what the server last reported. The skills' effects are the server's to
     * apply, so this only changes what the skill tree screen shows.
     */
    public void sync(int points, String[] ids) {
        this.points = points;
        unlocked.clear();
        unlocked.addAll(Arrays.asList(ids));
    }

    public boolean has(String id) {
        return unlocked.contains(id);
    }

    public boolean canUnlock(String id) {
        var node = tree.get(id);
        return node != null && !unlocked.contains(id) && points >= node.cost() && unlocked.containsAll(node.requires());
    }

    /**
     * Unlocks the skill on a living hero, spending its points; false and no change if {@link #canUnlock} says no.
     */
    public boolean unlock(String id, StatsComponent stats, AbilitiesComponent abilities) {
        if (!canUnlock(id)) return false;
        var node = tree.get(id);
        points -= node.cost();
        unlocked.add(id);
        stats.learn(node.build());
        node.grant().accept(abilities);
        return true;
    }

    /**
     * Gives a new hero every skill already unlocked. Call before its health and mana are made, so skills that raise
     * {@link io.github.asdru22.fridium.stats.Stat#MAX_HEALTH} count.
     */
    public void apply(StatsComponent stats, AbilitiesComponent abilities) {
        for (var id : unlocked) {
            var node = tree.get(id);
            stats.learn(node.build());
            node.grant().accept(abilities);
        }
    }
}
