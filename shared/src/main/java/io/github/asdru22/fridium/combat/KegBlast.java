package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.KegComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: a keg that blows up, as its {@link io.github.asdru22.fridium.content.abilities.KegUpgrade}s are told of it.
 *
 * @param self   the keg's entity, which is about to be gone
 * @param at     the ground it stood on
 * @param before how many blew up before it in the same chain
 * @param last   whether it sets off no other and none waits behind it
 * @param shot   tiles between it and its owner as the owner struck it; 0 for one that a foe or another keg set off
 */
public record KegBlast(Entity self, KegComponent keg, Vector3 at, int before, boolean last, float shot) {
}
