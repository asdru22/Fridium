package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Credit;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.combat.UnhealableComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.ImmovableComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.totems.TotemBoost;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.stats.Stat;

import java.util.ArrayList;

/**
 * Server side: turns a {@link TotemDef} into a totem planted by {@code owner}, on the owner's team. Its health is a
 * share of its owner's max health now ({@link TotemDef#healthShare}), raised by a {@link TotemBoost}, so foes go after it
 * and can destroy it; nothing heals it or pushes it. It falls to the ground if planted in the air. Clients add its sprite and show
 * its radius as {@link TotemDef#area}: a circle on the floor or a dome.
 */
public final class TotemSpawner {
    private TotemSpawner() {
    }

    /**
     * Plants {@code def} at {@code owner}'s feet for {@code source}, the {@link TotemComponent#source} that plants it;
     * nothing if the owner has no position. Call outside {@link World} iteration.
     */
    public static void plant(World world, TotemDef def, Entity owner, String source, TotemBoost boost) {
        owner.getComponent(TransformComponent.class)
            .ifPresent(t -> spawn(world, def, owner, source, boost, t.pos.x, t.pos.y, t.pos.z));
    }

    /**
     * Plants {@code def} at {@code f}, {@code g}, {@code h}, in place of the owner's oldest from the same {@code source}
     * if it already has {@link TotemBoost#standing} of them. Call outside {@link World} iteration.
     */
    public static Entity spawn(World world, TotemDef def, Entity owner, String source, TotemBoost boost,
                               float f, float g, float h) {
        makeRoom(world, owner, source, boost.standing());
        var planted = new TotemComponent(def, owner, source);
        planted.lifetime = boost.lifetime(def);
        planted.radius = boost.radius(def);
        planted.power = boost.power();
        planted.upgrades = boost.upgrades();
        var totem = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, h))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(GravityComponent.class, new GravityComponent(Hero.GRAVITY))
            .addComponent(TotemComponent.class, planted)
            .addComponent(HealthComponent.class,
                new HealthComponent(Combat.stat(owner, Stat.MAX_HEALTH) * def.healthShare() * boost.health()))
            .addComponent(UnhealableComponent.class, new UnhealableComponent())
            .addComponent(ImmovableComponent.class, new ImmovableComponent())
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.TOTEM, def.id()));
        def.area().mark(totem, planted.radius);
        owner.getComponent(TeamComponent.class).ifPresent(team -> totem.addComponent(TeamComponent.class, team));
        for (var upgrade : planted.upgrades) upgrade.planted(totem);
        return totem;
    }

    /**
     * Despawns the oldest totems {@code owner} has standing from {@code source}, so that one more keeps to
     * {@code limit}. Totems already dying do not count.
     */
    private static void makeRoom(World world, Entity owner, String source, int limit) {
        var standing = new ArrayList<Entity>();
        world.eachEntity(TotemComponent.class, (e, totem) -> {
            if (totem.source.equals(source) && sameOwner(totem.owner, owner) && Combat.alive(e)) standing.add(e);
        });
        // In spawn order, so the oldest come first.
        for (int i = 0; i <= standing.size() - limit; i++) world.despawn(standing.get(i));
    }

    /**
     * Whether both are the same hero: a player's hero that came back from death is a new entity, but its totems from
     * before still count.
     */
    private static boolean sameOwner(Entity a, Entity b) {
        if (a == b) return true;
        var player = Credit.ownerOf(a);
        return player.isPresent() && player.equals(Credit.ownerOf(b));
    }
}
