package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.ability.ArrowRainComponent;
import io.github.asdru22.fridium.components.ability.HeavyArrowComponent;
import io.github.asdru22.fridium.components.ability.KegComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.combat.HurtingGroundComponent;
import io.github.asdru22.fridium.components.combat.StuckArrowsComponent;
import io.github.asdru22.fridium.components.combat.TrapComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BelongingsTest {
    @Test
    void whatAnOwnerBroughtGoesWithItAndTheRestStays() {
        var world = new World();
        var ann = world.spawn();
        var bob = world.spawn();
        var orc = EnemySpawner.spawn(world, Enemies.ORC, 3, 1);
        var totem = world.spawn().addComponent(TotemComponent.class, new TotemComponent(Totems.SHIELD, ann, "test"));
        var gone = List.of(totem, arrow(world, ann), arrow(world, totem), world.spawn()
            .addComponent(ArrowRainComponent.class, new ArrowRainComponent(ann, 3, 1, 0, null)), world.spawn()
            .addComponent(KegComponent.class, new KegComponent(ann, null, HitArea.blow(new Sphere(3)), false, 10, new KegCast("test"), List.of())), world.spawn()
            .addComponent(HeavyArrowComponent.class, new HeavyArrowComponent(ann, null, HitArea.blow(new Sphere(1)), 0, 1)), world.spawn()
            .addComponent(TrapComponent.class, new TrapComponent(ann, new Sphere(1), Effects.STUNNED, 1)), world.spawn()
            .addComponent(HurtingGroundComponent.class, new HurtingGroundComponent(ann, null, new Sphere(1), 1)));
        var stays = List.of(arrow(world, bob), arrow(world, orc));
        var stuck = orc.getOrAdd(StuckArrowsComponent.class, StuckArrowsComponent::new);
        stuck.add(ann, 10);
        stuck.add(bob, 10);
        // Despawns happen as a system finishes.
        world.addSystem((w, delta) -> Belongings.despawn(w, ann)).update(0);
        for (var e : gone) assertFalse(world.contains(e));
        for (var e : stays) assertTrue(world.contains(e));
        assertEquals(0, stuck.take(ann));
        assertEquals(1, stuck.take(bob));
    }

    @Test
    void whatAHeroBroughtBeforeItsRevivalGoesWithItsNewBody() {
        var world = new World();
        var dead = world.spawn().addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(1));
        var revived = world.spawn().addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(1));
        var friend = world.spawn().addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(2));
        var totem = world.spawn().addComponent(TotemComponent.class, new TotemComponent(Totems.SHIELD, dead, "test"));
        var gone = List.of(totem, arrow(world, totem), world.spawn()
            .addComponent(HurtingGroundComponent.class, new HurtingGroundComponent(dead, null, new Sphere(1), 1)));
        var stays = world.spawn().addComponent(TotemComponent.class, new TotemComponent(Totems.SHIELD, friend, "test"));
        world.addSystem((w, delta) -> Belongings.despawn(w, revived)).update(0);
        for (var e : gone) assertFalse(world.contains(e));
        assertTrue(world.contains(stays));
    }

    private static Entity arrow(World world, Entity shooter) {
        return ProjectileSpawner.spawn(world, Projectiles.ARROW, shooter, new Vector3(2, 1, 5), new Vector3(),
            new Vector2(1, 0), 0, null);
    }
}
