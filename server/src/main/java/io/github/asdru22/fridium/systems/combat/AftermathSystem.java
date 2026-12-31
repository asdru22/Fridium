package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Aftermath;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.combat.AftermathComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Does what this tick's hits leave for the foes around whoever they hit ({@link AftermathComponent}). Runs after every
 * system that lands hits and before the dead are taken away. What it sets off itself waits for the next tick.
 */
public final class AftermathSystem implements GameSystem {
    private final HitResolver hits;
    private final List<Center> centers = new ArrayList<>();

    public AftermathSystem(HitResolver hits) {
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(AftermathComponent.class, TransformComponent.class,
            (e, aftermath, t) -> centers.add(new Center(e, new Vector3(t.pos), aftermath.pending)));
        for (var center : centers) center.entity.removeComponent(AftermathComponent.class);
        for (var center : centers) for (var aftermath : center.pending) spread(world, center, aftermath);
        centers.clear();
    }

    private void spread(World world, Center center, Aftermath aftermath) {
        var middle = HitboxComponent.middle(center.entity, center.at);
        world.eachEntity(HealthComponent.class, TransformComponent.class, (foe, health, t) -> {
            if (foe == center.entity || !hits.canFollowUp(aftermath.by(), foe)) return;
            if (aftermath.area().reaches(HitboxComponent.of(foe).gap(middle, t.pos)))
                aftermath.reach(hits, foe, t.pos, center.at);
        });
    }

    /**
     * An entity that was hit, where it stood, and what its hits leave to do.
     */
    private record Center(Entity entity, Vector3 at, List<Aftermath> pending) {
    }
}
