package io.github.asdru22.fridium.ai;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.ai.RoamComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;

/**
 * Whether and at whom a mob may start an attack it announces, such as a rush or a slam. Asked by every such attack, so a
 * mob with several never does two at once: the one that starts makes it {@link CommittedComponent committed}.
 */
public final class AttackChance {
    private AttackChance() {
    }

    /**
     * Whether nothing else keeps {@code mob}, standing at {@code pos}, busy: it stands on the ground, is not pushed, does
     * not wind up a strike and does not walk back home.
     */
    public static boolean free(Ground level, Entity mob, Vector3 pos) {
        return Combat.alive(mob)
            && !mob.hasComponent(CommittedComponent.class)
            && mob.getComponent(KnockbackComponent.class).filter(KnockbackComponent::active).isEmpty()
            && mob.getComponent(StrikeComponent.class).filter(StrikeComponent::windingUp).isEmpty()
            && mob.getComponent(RoamComponent.class).filter(roam -> roam.returning).isEmpty()
            && mob.getComponent(ChaseAIComponent.class).map(ai -> ai.chasing).orElse(true)
            && Collision.onGround(level, pos);
    }

    /**
     * Where the hero {@code mob} chases stands, picked as {@link io.github.asdru22.fridium.systems.ai.ChaseSystem} does
     * among {@code targets}; null when it chases nobody, or a pet or a totem.
     */
    public static Vector3 hero(Targeting targets, Entity mob, Vector3 pos) {
        var aggro = mob.getComponent(AggroComponent.class).orElse(null);
        Entity target;
        if (aggro != null && !aggro.taunted && aggro.target != null) {
            target = aggro.target;
        } else {
            var foe = targets.foe(mob, pos);
            target = foe == null ? null : foe.entity();
        }
        if (target == null || !target.hasComponent(PlayerComponent.class) || !Combat.alive(target)) return null;
        return target.getComponent(TransformComponent.class)
            .map(t -> t.pos).orElse(null);
    }
}
