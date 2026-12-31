package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.perks.Rescue;
import io.github.asdru22.fridium.components.ability.SanctuaryComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: every hero standing in an allied {@link SanctuaryComponent} totem that has saved nobody yet holds a
 * {@link Rescue}, and loses it on leaving, or when the totem is gone or spent. Pets and other allies get none. Worked
 * out anew each tick, so nothing has to be told when a totem goes. Add it before the systems that deal hits.
 */
public final class SanctuarySystem implements GameSystem {
    /**
     * What the rescues are held under in {@link PerksComponent}.
     */
    private static final Object KEY = SanctuarySystem.class;

    private final List<Dome> domes = new ArrayList<>();

    @Override
    public void update(World world, float delta) {
        domes.clear();
        world.eachEntity(SanctuaryComponent.class, TotemComponent.class, (e, sanctuary, totem) -> {
            if (!sanctuary.spent && Combat.alive(e)) e.getComponent(TransformComponent.class)
                .ifPresent(t -> domes.add(new Dome(e, sanctuary, HitboxComponent.middle(e, t.pos), totem.reach)));
        });
        world.eachEntity(PerksComponent.class, TransformComponent.class, (hero, perks, t) -> {
            if (!hero.hasComponent(PlayerComponent.class)) return;
            var around = domes.stream().filter(dome -> dome.holds(hero, t.pos)).map(Dome::sanctuary).toList();
            if (around.isEmpty()) perks.remove(KEY);
            else perks.add(KEY, new Rescue(around));
        });
    }

    private record Dome(Entity totem, SanctuaryComponent sanctuary, Vector3 middle, ReachShape reach) {
        boolean holds(Entity hero, Vector3 pos) {
            return HitResolver.allied(totem, hero) && reach.reaches(HitboxComponent.of(hero).gap(middle, pos));
        }
    }
}
