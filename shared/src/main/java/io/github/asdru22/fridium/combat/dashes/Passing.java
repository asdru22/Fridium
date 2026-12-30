package io.github.asdru22.fridium.combat.dashes;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.DashBlow;
import io.github.asdru22.fridium.combat.DashHits;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Hits;
import io.github.asdru22.fridium.combat.StruckArea;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.HashSet;
import java.util.Set;

/**
 * Hits each foe the dash passes within {@link #RADIUS} tiles, once per dash, and pushes it along the dash.
 */
public final class Passing implements DashHits {
    /**
     * How close a target must come to the dasher to be hit, in tiles.
     */
    private static final float RADIUS = 0.6f;

    public final DashBlow blow;
    /**
     * Entities already hit by this dash, so none is hit twice.
     */
    private final Set<Entity> struck = new HashSet<>();

    public Passing(DashBlow blow) {
        this.blow = blow;
    }

    @Override
    public void moving(World world, HitResolver hits, Entity self, DashComponent dash, Vector3 at) {
        Hits.eachTarget(world, hits, self, (target, t) -> {
            if (struck.contains(target) || Vector2.dst(at.x, at.y, t.pos.x, t.pos.y) > RADIUS) return;
            struck.add(target);
            blow.land(hits, self, target, dash.dir);
        });
        hits.strikeBlocks(world, self, StruckArea.around(at, RADIUS));
    }
}
