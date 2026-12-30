package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * Something an entity does about a hit, beyond stats: hit harder, block, heal on hit, hurt back, and so on. Held by its
 * {@link io.github.asdru22.fridium.components.combat.PerksComponent}, built from what it wears
 * ({@link io.github.asdru22.fridium.stats.Loadout}) or added for a while. Server side: {@link HitResolver} calls the
 * hooks about hits. {@link #outgoing}, {@link #incoming}, {@link #dealing}, {@link #soaking} and {@link #survives} have a
 * say before the damage is dealt; the others, named {@code on...}, answer what happened. Those get the resolver, so a perk that deals a hit lands it the
 * same way as any other, or leaves an {@link Aftermath} for those around the target; {@link #onHit}, {@link #onHurt}
 * and {@link #onKill} never run for a dodged or blocked hit. {@link #attacking}, {@link #onCast}, {@link #tick} and
 * {@link #takenOff} are called by others, for what a perk saves up between hits. As {@link DescriptionArgs}, it gives the numbers the
 * description of what holds it (an enchantment, a set) names; none unless it overrides {@link #args}.
 */
public interface Perk extends DescriptionArgs {
    @Override
    default Map<String, Double> args(StatsComponent stats) {
        return Map.of();
    }

    /**
     * Whether it is about the hits of its holder's weapon only: such a one goes with the weapon a hit started with, not
     * with the one worn as it lands ({@link Hit#with}).
     */
    default boolean ofWeapon() {
        return false;
    }

    /**
     * Mana an attack of {@code self}'s weapon takes, asked as it starts; {@code cost} is what it would take without this
     * perk. Never more than {@code self} has once it has {@code cost}: with less mana than
     * {@link io.github.asdru22.fridium.stats.Stat#ATTACK_MANA_COST} the attack is refused, which is all a client knows.
     */
    default double attackMana(Entity self, double cost) {
        return cost;
    }

    /**
     * {@code self} started an attack of its weapon, before it hits anything: called once for each, whether it will hit
     * or not.
     *
     * @param mana what the attack took, or would have if time did not stand still for {@code self}
     * @return the share of its damage each hit of this attack deals: 1 for all of it
     */
    default double onAttack(HitResolver hits, Entity self, double mana) {
        return 1;
    }

    /**
     * {@code self} just shot {@code shot} with its weapon, before it flies: called once per attack, not for the shots of
     * one made again ({@link AttackBoost#repeats}). Called outside {@link World} iteration.
     */
    default void onShot(Entity self, ProjectileComponent shot) {
    }

    /**
     * {@code self} made the first strike of a melee attack, and all its hits are over.
     *
     * @param landed how many foes took it; those that dodged or blocked it do not count
     */
    default void onSwing(HitResolver hits, Entity self, int landed) {
    }

    /**
     * {@code hit}, which {@code self} is about to deal to {@code target}, as it goes on: changed, or as it is. Called
     * first of all, so the target may still dodge or block it. Damage is before the target's defense.
     */
    default Hit outgoing(Entity self, Entity target, Hit hit) {
        return hit;
    }

    /**
     * {@code hit}, which {@code self} did not dodge, as it goes on: changed, as it is, or {@link Hit#block blocked}, and
     * then no other perk is asked. Damage is before {@code self}'s defense.
     *
     * @param attacker null for a hit nobody dealt
     * @param away     the way the hit pushes, on the f and g axes, so it comes from the opposite side; may be zero
     */
    default Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
        return hit;
    }

    /**
     * {@code hit}, which {@code self} deals to {@code target}, as it goes on: changed, or as it is. Its last say: nothing
     * avoided the hit, and its damage is after the target's defense and shield, so what it returns is what health loses.
     */
    default Hit dealing(Entity self, Entity target, Hit hit) {
        return hit;
    }

    /**
     * {@code hit}, about to take health from {@code self}, as it goes on: with less damage, or as it is. Asked last of
     * all, after {@link #dealing}: its damage is what defense and a shield let through.
     *
     * @param attacker null for a hit nobody dealt
     */
    default Hit soaking(Entity self, Entity attacker, Hit hit) {
        return hit;
    }

    /**
     * Whether {@code self} stays at 1 health though {@code fatal} would kill it. Asked only then, and no other perk is
     * asked once one says yes, so a perk with a limited number of rescues can count this as one.
     *
     * @param attacker null for a hit nobody dealt
     */
    default boolean survives(Entity self, Entity attacker, Hit fatal) {
        return false;
    }

    /**
     * {@code self} blocked {@code blocked} from {@code attacker}, which may be null for a hit nobody dealt.
     *
     * @param blocked the hit as it would have gone on, so its damage is what was kept off, before defense
     */
    default void onBlock(HitResolver hits, Entity self, Entity attacker, Hit blocked) {
    }

    /**
     * {@code self} dodged {@code dodged} from {@code attacker}, which may be null for a hit nobody dealt.
     *
     * @param dodged the hit as it would have gone on
     */
    default void onDodge(HitResolver hits, Entity self, Entity attacker, Hit dodged) {
    }

    /**
     * {@code self} landed {@code landed} on {@code target}.
     */
    default void onHit(HitResolver hits, Entity self, Entity target, Hit landed) {
    }

    /**
     * {@code self} took {@code landed} from {@code attacker}, which may be null for a hit nobody dealt.
     */
    default void onHurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
    }

    /**
     * {@code killing}, a hit by {@code self}, killed {@code victim}. Called after {@link #onHit}.
     *
     * @param excess damage of {@code killing} beyond the health {@code victim} had left
     */
    default void onKill(HitResolver hits, Entity self, Entity victim, Hit killing, double excess) {
    }

    /**
     * {@code boost}, what becomes of the attack {@code self} starts now with its weapon, as it goes on: changed, or as it
     * is. Called once per attack, whether it will hit anyone or not, and not for its repeats ({@link AttackBoost}).
     */
    default AttackBoost attacking(Entity self, AttackBoost boost) {
        return boost;
    }

    /**
     * {@code self} cast an ability, which has done what it does at once; a refused cast is none, and neither is using an
     * artefact. Called outside {@link World} iteration.
     *
     * @param paid mana it cost, 0 for a free one
     */
    default void onCast(HitResolver hits, World world, Entity self, double paid) {
    }

    /**
     * Called every tick while {@code self} lives, before it attacks. Entities are being iterated, so it spawns none.
     */
    default void tick(Entity self) {
    }

    /**
     * {@code self} no longer has this from what it wears, or forgets the skill that gave it: gives up whatever it had saved
     * up, or getting it again would bring that back.
     */
    default void takenOff(Entity self) {
    }
}
