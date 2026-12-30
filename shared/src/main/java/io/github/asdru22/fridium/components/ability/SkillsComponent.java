package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.content.skills.Archetype;
import io.github.asdru22.fridium.content.skills.Shut;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTree;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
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

    /**
     * The skills of a player who unlocked {@code picked}, in that order, and has {@code points} left. No body has them
     * yet: each gets them through {@link #apply}.
     *
     * @throws IllegalArgumentException for a skill {@code tree} does not have, or one that could not be unlocked after
     *                                  those before it
     */
    public static SkillsComponent owning(SkillTree tree, Collection<SkillNode> picked, int points) {
        var skills = new SkillsComponent(tree, picked.stream().mapToInt(SkillNode::cost).sum() + points);
        for (var node : picked) {
            if (!tree.contains(node))
                throw new IllegalArgumentException(tree.hero() + "'s tree has no skill " + node.id());
            if (!skills.buy(node))
                throw new IllegalArgumentException(tree.hero() + " cannot unlock " + node.id() + " after "
                    + List.of(skills.unlockedIds()));
        }
        return skills;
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
        for (var id : ids) unlocked.add(tree.require(id));
    }

    /**
     * The perks of every unlocked skill, in unlock order.
     */
    public List<Perk> perks() {
        return unlocked.stream().flatMap(node -> node.perks().stream()).toList();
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
     * Whether {@code node} can be unlocked now: not yet unlocked, {@link SkillTree#open open} and affordable.
     */
    public boolean canUnlock(SkillNode node) {
        return !has(node) && shut(node).isEmpty();
    }

    /**
     * What keeps {@code node} from being unlocked: what the tree says, then the points. Empty if nothing does, or if it
     * already is.
     */
    public Optional<Shut> shut(SkillNode node) {
        if (has(node)) return Optional.empty();
        return tree.shut(node, unlocked)
            .or(() -> points >= node.cost() ? Optional.empty() : Optional.of(new Shut.Points(node.cost() - points)));
    }

    /**
     * The unlocked rival that keeps {@code node} from ever being unlocked, if any.
     */
    public Optional<SkillNode> lockedBy(SkillNode node) {
        return tree.lockedBy(node, unlocked);
    }

    /**
     * {@link SkillTree#counter} of the unlocked skills.
     */
    public int counter(Archetype archetype) {
        return tree.counter(archetype, unlocked);
    }

    /**
     * {@link SkillTree#nextGate} for the unlocked skills.
     */
    public OptionalInt nextGate(Archetype archetype) {
        return tree.nextGate(archetype, unlocked);
    }

    /**
     * Unlocks the skill on a living hero, spending its points; false and no change if {@link #canUnlock} says no.
     */
    public boolean unlock(SkillNode node, StatsComponent stats, AbilitiesComponent abilities) {
        if (!buy(node)) return false;
        give(node, stats, abilities);
        return true;
    }

    /**
     * {@link #unlock} without a body to give the skill to.
     */
    private boolean buy(SkillNode node) {
        if (!canUnlock(node)) return false;
        points -= node.cost();
        unlocked.add(node);
        return true;
    }

    private static void give(SkillNode node, StatsComponent stats, AbilitiesComponent abilities) {
        stats.learn(node.build());
        node.grant().accept(abilities);
    }

    /**
     * {@link #unlock} for a skill a client asked for by id, the only form it can arrive in; false for an id the tree
     * does not have.
     */
    public boolean unlockById(String id, StatsComponent stats, AbilitiesComponent abilities) {
        return tree.get(id).map(node -> unlock(node, stats, abilities)).orElse(false);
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
     * Makes {@code n} the points left to spend.
     *
     * @throws IllegalArgumentException for a negative {@code n}
     */
    public void setPoints(int n) {
        if (n < 0) throw new IllegalArgumentException("Negative skill points " + n);
        points = n;
    }

    /**
     * Forgets every unlocked skill and gives back the points each cost. A living hero with them must lose them too
     * ({@link io.github.asdru22.fridium.entities.Hero#forgetSkills}).
     */
    public void reset() {
        points += spent();
        unlocked.clear();
    }

    /**
     * Points all unlocked skills cost together: what {@link #reset} gives back.
     */
    public int spent() {
        return unlocked.stream().mapToInt(SkillNode::cost).sum();
    }

    /**
     * Gives a new hero every skill already unlocked, in unlock order, so a change binds over the ability it changes.
     * Call before its health and mana are made, so skills that raise
     * {@link io.github.asdru22.fridium.stats.Stat#MAX_HEALTH} count.
     */
    public void apply(StatsComponent stats, AbilitiesComponent abilities) {
        for (var node : unlocked) give(node, stats, abilities);
    }
}
