package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTree;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Server side: a player's skill points and unlocked skills. It belongs to the player, not to one hero: each new hero
 * of theirs gets this same instance and {@link #apply applies} it while it is being built, so skills survive death.
 */
public final class SkillsComponent implements Component {
    private final SkillTree tree;
    /**
     * Unlocked skills, in unlock order.
     */
    private final Set<SkillNode> unlocked = new LinkedHashSet<>();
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
     * The ids of {@link #unlocked}, in the same order, for sending over the network.
     */
    public String[] unlockedIds() {
        return unlocked.stream().map(SkillNode::id).toArray(String[]::new);
    }

    /**
     * Client side: replaces the state with what the server last reported, as ids. The skills' effects are the
     * server's to apply, so this only changes what the skill tree screen shows.
     *
     * @throws IllegalArgumentException for an id the tree does not have
     */
    public void sync(int points, String[] ids) {
        this.points = points;
        unlocked.clear();
        for (var id : ids) {
            var node = tree.get(id);
            if (node == null) throw new IllegalArgumentException("Unknown skill " + id);
            unlocked.add(node);
        }
    }

    public boolean has(SkillNode node) {
        return unlocked.contains(node);
    }

    /**
     * Whether any unlocked skill is cast with a combo.
     */
    public boolean hasCombo() {
        return unlocked.stream().anyMatch(node -> node.combo() != null);
    }

    /**
     * Whether {@code node} can be unlocked now: not yet unlocked, affordable, what it requires unlocked, and no
     * {@link SkillTree#rivals rival} unlocked.
     */
    public boolean canUnlock(SkillNode node) {
        return !unlocked.contains(node) && points >= node.cost() && node.requires().met(unlocked)
            && lockedBy(node) == null;
    }

    /**
     * The unlocked rival that keeps {@code node} from ever being unlocked, or null.
     */
    public SkillNode lockedBy(SkillNode node) {
        for (var rival : tree.rivals(node))
            if (unlocked.contains(rival)) return rival;
        return null;
    }

    /**
     * Unlocks the skill on a living hero, spending its points; false and no change if {@link #canUnlock} says no.
     */
    public boolean unlock(SkillNode node, StatsComponent stats, AbilitiesComponent abilities) {
        if (!canUnlock(node)) return false;
        points -= node.cost();
        unlocked.add(node);
        stats.learn(node.build());
        node.grant().accept(abilities);
        return true;
    }

    /**
     * {@link #unlock} for a skill a client asked for by id, the only form it can arrive in; false for an id the tree
     * does not have.
     */
    public boolean unlockById(String id, StatsComponent stats, AbilitiesComponent abilities) {
        var node = tree.get(id);
        return node != null && unlock(node, stats, abilities);
    }

    /**
     * Adds {@code n} points to spend, such as one per level gained.
     *
     * @throws IllegalArgumentException for a negative {@code n}
     */
    public void grantPoints(int n) {
        if (n < 0) throw new IllegalArgumentException("Negative skill points " + n);
        points += n;
    }

    /**
     * Gives a new hero every skill already unlocked. Call before its health and mana are made, so skills that raise
     * {@link io.github.asdru22.fridium.stats.Stat#MAX_HEALTH} count.
     */
    public void apply(StatsComponent stats, AbilitiesComponent abilities) {
        for (var node : unlocked) {
            stats.learn(node.build());
            node.grant().accept(abilities);
        }
    }
}
