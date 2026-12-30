package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.components.npc.NpcComponent;
import io.github.asdru22.fridium.components.npc.VisitComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.npcs.NpcWindow;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Reach;

import java.util.Optional;
import java.util.Set;

/**
 * Server side: an NPC standing on the floor. It has no health, no team and no body to run into, so no system that hurts,
 * chases, pushes or blocks finds it. A hero near it clicks it to open its window
 * ({@link io.github.asdru22.fridium.systems.npc.VisitSystem}).
 */
public final class Npc {
    /**
     * How close a hero must be to open an NPC's window.
     */
    public static final Reach.Range REACH = new Reach.Range(1.5f, 1f);
    /**
     * How close it must stay to keep it open: farther than {@link #REACH}, so that a step or a jump on the spot does not
     * close it.
     */
    public static final Reach.Range KEEP = new Reach.Range(2.5f, 2f);

    private Npc() {
    }

    public static Entity spawn(World world, NpcDef def, float f, float g) {
        return spawn(world, def, Set.of(), f, g);
    }

    /**
     * An NPC nobody sees or clicks while a mob from one of the markers {@code keepers} lives.
     */
    public static Entity spawn(World world, NpcDef def, Set<Marker> keepers, float f, float g) {
        var npc = new NpcComponent(def, keepers);
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(NpcComponent.class, npc)
            .addComponent(VisibilityComponent.class, new VisibilityComponent(connection -> !npc.shut))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.NPC, def.id()));
    }

    /**
     * Whether {@code hero} may go on dealing with {@code npc}: it is not dying and is still within {@link #KEEP}.
     */
    public static boolean keeps(Entity hero, Entity npc) {
        var from = hero.getComponent(TransformComponent.class);
        var at = npc.getComponent(TransformComponent.class);
        return !hero.hasComponent(DyingComponent.class) && from.isPresent() && at.isPresent()
            && Reach.within(from.get().pos, at.get().pos, KEEP);
    }

    /**
     * The NPC with network id {@code id} if {@code hero} has its window open, that window is a {@code window}, and it may
     * go on dealing with it: what everything a player does in a window asks first.
     */
    public static Optional<Entity> visited(Entity hero, NpcWindow window, int id) {
        return hero.getComponent(VisitComponent.class).map(VisitComponent::npc)
            .filter(npc -> npc.getComponent(NetIdComponent.class).filter(n -> n.id() == id).isPresent())
            .filter(npc -> npc.getComponent(NpcComponent.class).filter(n -> n.def.window() == window).isPresent())
            .filter(npc -> keeps(hero, npc));
    }
}
