package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * How a mob rushes along a straight line it showed on the floor first: data only, given to it by
 * {@link io.github.asdru22.fridium.content.enemies.BullRush} and run by
 * {@link io.github.asdru22.fridium.systems.combat.RushSystem}.
 *
 * @param nearest       tiles from its target under which it does not start
 * @param length        tiles it rushes, when nothing stops it; it starts at targets up to this far
 * @param warning       seconds players see the line before it runs. The server winds up a little longer, as clients draw
 *                      the past
 * @param speed         tiles per second it runs at
 * @param damage        times the mob's own attack ({@link Combat#attack}) each hit deals, before defense
 * @param knockback     tiles it pushes whom it hits
 * @param cooldown      seconds after one, finished or interrupted, before the next may start
 * @param halfWidth     tiles from the line to the side of someone's body within which it hits
 * @param interruptible whether a hero's own hit from behind ends it while it winds up
 * @param needsSight    whether it only starts with a clear way to its target; one that does not also starts at a target
 *                      behind cover, and runs into the cover
 * @param hurry         when its warning is shorter; null for never
 * @param end           what happens when it stops
 */
public record Rush(float nearest, float length, float warning, float speed, double damage, float knockback,
                   float cooldown, float halfWidth, boolean interruptible, boolean needsSight, Hurry hurry,
                   RushEnd end) {
    /**
     * That of a rush whose def does not say: whoever the body touches.
     */
    private static final float HALF_WIDTH = 0.25f;

    /**
     * A rush that can be interrupted, needs a clear way to its target and ends with nothing more.
     */
    public Rush(float nearest, float length, float warning, float speed, double damage, float knockback,
                float cooldown) {
        this(nearest, length, warning, speed, damage, knockback, cooldown, HALF_WIDTH, true, true, null, RushEnd.NOTHING);
    }

    /**
     * This rush, hitting within {@code tiles} to each side of its line.
     */
    public Rush reaching(float tiles) {
        return new Rush(nearest, length, warning, speed, damage, knockback, cooldown, tiles, interruptible, needsSight, hurry, end);
    }

    /**
     * This rush, which no hit interrupts.
     */
    public Rush unstoppable() {
        return new Rush(nearest, length, warning, speed, damage, knockback, cooldown, halfWidth, false, needsSight, hurry, end);
    }

    /**
     * This rush, also started at a target behind cover.
     */
    public Rush throughCover() {
        return new Rush(nearest, length, warning, speed, damage, knockback, cooldown, halfWidth, interruptible, false, hurry, end);
    }

    /**
     * This rush, doing {@code end} when it stops.
     */
    public Rush endingWith(RushEnd end) {
        return new Rush(nearest, length, warning, speed, damage, knockback, cooldown, halfWidth, interruptible, needsSight, hurry, end);
    }

    /**
     * This rush, warning only {@code seconds} while {@code effect} runs on the mob.
     */
    public Rush hurriedBy(EffectDef effect, float seconds) {
        return new Rush(nearest, length, warning, speed, damage, knockback, cooldown, halfWidth, interruptible, needsSight, new Hurry(effect, seconds), end);
    }

    /**
     * Seconds players see the line of a rush that {@code mob} starts now.
     */
    public float warning(Entity mob) {
        if (hurry == null) return warning;
        return mob.getComponent(EffectsComponent.class)
            .filter(effects -> effects.active().stream().anyMatch(active -> active.def == hurry.effect))
            .map(effects -> hurry.warning).orElse(warning);
    }

    /**
     * A {@code warning} in seconds that holds in place of the usual one while {@code effect} runs on the mob.
     */
    public record Hurry(EffectDef effect, float warning) {
    }
}
