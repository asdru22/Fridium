package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Component;

/**
 * A square speck on its own entity, in world space like {@link io.github.asdru22.fridium.components.physics.TransformComponent}. It falls, bounces on the floor and fades
 * out over the last part of its life. {@link io.github.asdru22.fridium.systems.render.world.ParticleSystem} moves and
 * draws it.
 */
public final class ParticleComponent implements Component {
    public final Vector3 pos;
    /**
     * Tiles per second on f, g and h.
     */
    public final Vector3 vel;
    public final Color color;
    /**
     * Side of the square, in game pixels.
     */
    public final int size;
    public final float life;
    public float age;

    public ParticleComponent(Vector3 pos, Vector3 vel, Color color, int size, float life) {
        this.pos = pos;
        this.vel = vel;
        this.color = color;
        this.size = size;
        this.life = life;
    }

    public boolean finished() {
        return age >= life;
    }

    /**
     * Full for the first 60% of its life, then fading to 0.
     */
    public float alpha() {
        return Math.clamp((1 - age / life) / 0.4f, 0f, 1f);
    }
}
