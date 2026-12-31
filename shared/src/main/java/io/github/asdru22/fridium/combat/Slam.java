package io.github.asdru22.fridium.combat;


/**
 * How a mob strikes everyone around it at once, announced on the floor first: data only, given to it by
 * {@link io.github.asdru22.fridium.content.enemies.GroundSlam} and run by
 * {@link io.github.asdru22.fridium.systems.combat.SlamSystem}. Whoever has a wall or a pillar between them and the mob is
 * not hit, unless its {@code reach} says otherwise.
 *
 * @param trigger   tiles from its middle to a hero's body, with nothing between them, at which it starts
 * @param reach     how far around its middle it hits, and whether walls stop it
 * @param warning   seconds players see the area before it hits. The server winds up a little longer, as clients draw the
 *                  past
 * @param damage    times the mob's own attack ({@link Combat#attack}) it deals, before defense
 * @param knockback tiles it pushes whom it hits
 * @param cooldown  seconds after one before the next may start
 */
public record Slam(float trigger, HitArea reach, float warning, double damage, float knockback, float cooldown) {
}
