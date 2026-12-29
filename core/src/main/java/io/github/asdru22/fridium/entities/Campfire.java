package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.hold.HoldableComponent;
import io.github.asdru22.fridium.components.level.CampfireComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.components.net.VisibilityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.systems.hold.CampfireRule;

import java.util.List;
import java.util.Set;

/**
 * Server side: a campfire on the floor, which a hero next to it holds to heal, once per player
 * ({@link io.github.asdru22.fridium.systems.hold.HoldSystem}, {@link CampfireRule}). It is two entities on one spot: the
 * fire, which only those see who may still use it, and its ashes, which only the others see. So each player sees whether
 * the fire has something left for it.
 */
public final class Campfire {
    /**
     * How close a hero must be to use it.
     */
    public static final Reach.Range REACH = new Reach.Range(1.5f, 1f);
    /**
     * Seconds a player holds the button on it.
     */
    public static final float HOLD = 2f;
    /**
     * Share of its own max health it heals a hero.
     */
    public static final double HEAL = 0.5;
    /**
     * The looks sent with it: burning, and burnt out.
     */
    public static final String FIRE = "fire", ASHES = "ashes";

    private Campfire() {
    }

    /**
     * A campfire at (f, g) that healed the heroes of the players {@code usedBy} already, players being told apart by
     * {@code ids}. Returns the fire and its ashes, neither on the ground yet.
     */
    public static List<Entity> spawn(World world, Set<String> usedBy, PlayerIds ids, float f, float g) {
        var campfire = new CampfireComponent();
        campfire.usedBy.addAll(usedBy);
        var fire = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(CampfireComponent.class, campfire)
            .addComponent(HoldableComponent.class, new HoldableComponent(HOLD, REACH, new CampfireRule(ids)))
            .addComponent(VisibilityComponent.class,
                new VisibilityComponent(connection -> !campfire.usedBy.contains(ids.of(connection))))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.CAMPFIRE, FIRE));
        AreaLook.WARMTH.mark(fire, REACH.radius());
        var ashes = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(VisibilityComponent.class,
                new VisibilityComponent(connection -> campfire.usedBy.contains(ids.of(connection))))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.CAMPFIRE, ASHES));
        return List.of(fire, ashes);
    }
}
