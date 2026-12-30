package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.ability.ArrowRainComponent;
import io.github.asdru22.fridium.components.ability.HeavyArrowComponent;
import io.github.asdru22.fridium.components.ability.KegComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.combat.HurtingGroundComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.SlowFieldComponent;
import io.github.asdru22.fridium.components.combat.StuckArrowsComponent;
import io.github.asdru22.fridium.components.combat.TrapComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: what an entity brought into the world that acts for it: its pets, totems, projectiles, arrow rains, heavy arrows, slow fields,
 * hurting ground, traps, kegs and arrows stuck in foes, and what those brought in turn.
 */
public final class Belongings {
    /**
     * Owners followed at most, so a loop of owners cannot hang the server.
     */
    private static final int MAX_DEPTH = 8;

    private Belongings() {
    }

    /**
     * Despawns everything of {@code owner}, which is leaving: nothing it left behind fights on without it.
     */
    public static void despawn(World world, Entity owner) {
        world.eachEntity(FollowOwnerComponent.class, (e, pet) -> despawn(world, e, pet.owner(), owner));
        world.eachEntity(TotemComponent.class, (e, totem) -> despawn(world, e, totem.owner, owner));
        world.eachEntity(ProjectileComponent.class, (e, shot) -> despawn(world, e, shot.shooter, owner));
        world.eachEntity(ArrowRainComponent.class, (e, rain) -> despawn(world, e, rain.shooter, owner));
        world.eachEntity(HeavyArrowComponent.class, (e, arrow) -> despawn(world, e, arrow.shooter, owner));
        world.eachEntity(SlowFieldComponent.class, (e, field) -> despawn(world, e, field.owner, owner));
        world.eachEntity(HurtingGroundComponent.class, (e, ground) -> despawn(world, e, ground.owner, owner));
        world.eachEntity(TrapComponent.class, (e, trap) -> despawn(world, e, trap.owner(), owner));
        world.each(StuckArrowsComponent.class, stuck -> stuck.take(owner));
        world.eachEntity(KegComponent.class, (e, keg) -> despawn(world, e, keg.owner, owner));
    }

    /**
     * Despawns {@code e}, brought by {@code by}, if that is {@code owner}, an earlier body of it
     * ({@link Credit#sameHero}), or a pet or totem of either.
     */
    private static void despawn(World world, Entity e, Entity by, Entity owner) {
        for (int depth = 0; by != null && depth < MAX_DEPTH; depth++) {
            if (Credit.sameHero(by, owner)) {
                world.despawn(e);
                return;
            }
            by = Credit.owner(by);
        }
    }
}
