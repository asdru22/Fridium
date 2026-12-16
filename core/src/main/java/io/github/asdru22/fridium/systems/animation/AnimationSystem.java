package io.github.asdru22.fridium.systems.animation;

import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.animation.AnimatorComponent.Action;
import io.github.asdru22.fridium.components.animation.SquishComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Advances animations and picks walk or idle from horizontal movement. A one-shot action, such as an attack, plays
 * to its end first: the end of its clip, or {@link AnimatorComponent#ACTION_TIME} on the server, which has no
 * {@link VisualComponent}. {@link DyingComponent} entities freeze, as do the walk and idle loops of one off the ground
 * ({@link SquishComponent#airborne}, client only), which holds the frame it took off with; one-shot actions play on.
 */
public final class AnimationSystem implements GameSystem {
    private static boolean finished(Entity e, AnimatorComponent anim) {
        return e.getComponent(VisualComponent.class)
            .map(v -> v.clip(anim.action()).front().isAnimationFinished(anim.time()))
            .orElse(anim.time() >= AnimatorComponent.ACTION_TIME);
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(AnimatorComponent.class, (e, anim) -> {
            if (e.hasComponent(DyingComponent.class)) return; // dying entities hold their last frame
            if (!anim.oneShot() && e.getComponent(SquishComponent.class).map(s -> s.airborne).orElse(false)) return;
            anim.advance(delta);
            if (anim.oneShot() && !finished(e, anim)) return;

            boolean moving = e.getComponent(VelocityComponent.class).map(v -> v.v.x != 0 || v.v.y != 0).orElse(false);
            anim.loop(moving ? Action.WALK : Action.IDLE);
        });
    }
}
