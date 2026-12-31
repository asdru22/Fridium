package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.ReachShape;

/**
 * What an attack over an area holds: how far around its middle it hits, and whether walls stop it.
 *
 * @param throughWalls whether it also hits whom a wall hides from its middle ({@link HitResolver#open})
 */
public record HitArea(ReachShape shape, boolean throughWalls) {
    /**
     * That of what strikes outward from its middle, such as an explosion: walls stop it.
     */
    public static HitArea blow(ReachShape shape) {
        return new HitArea(shape, false);
    }

    /**
     * That of what lies there or only has an effect, such as burning ground or a pull: no wall stops it.
     */
    public static HitArea lying(ReachShape shape) {
        return new HitArea(shape, true);
    }

    /**
     * This one, reaching as far as {@code shape}.
     */
    public HitArea with(ReachShape shape) {
        return new HitArea(shape, throughWalls);
    }

    /**
     * Tiles it reaches along the floor ({@link ReachShape#width}).
     */
    public float width() {
        return shape.width();
    }

    /**
     * Whether it hits {@code target}, standing at {@code feet}, from its middle {@code at}.
     */
    public boolean reaches(HitResolver hits, Vector3 at, Entity target, Vector3 feet) {
        return reaches(hits, at, at, target, feet);
    }

    /**
     * {@link #reaches(HitResolver, Vector3, Entity, Vector3)} for one whose middle {@code at} is on the ground: walls are
     * looked for from {@code from}, a bit over it, as every step would be one for what lies on the floor.
     */
    public boolean reaches(HitResolver hits, Vector3 at, Vector3 from, Entity target, Vector3 feet) {
        return shape.reaches(HitboxComponent.of(target).gap(at, feet)) && (throughWalls || hits.open(from, target, feet));
    }

    /**
     * What it strikes that is no target of its own, from its middle {@code at}.
     */
    public StruckArea struck(HitResolver hits, Vector3 at) {
        return struck(hits, at, at);
    }

    /**
     * {@link #struck(HitResolver, Vector3)} for one whose middle is on the ground, walls looked for from {@code from}.
     */
    public StruckArea struck(HitResolver hits, Vector3 at, Vector3 from) {
        var around = StruckArea.around(at, shape);
        return throughWalls ? around : hits.open(from, around);
    }
}
