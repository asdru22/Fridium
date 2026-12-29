package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.hold.HoldRule;
import io.github.asdru22.fridium.components.level.CampfireComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.strings.Txt;

/**
 * A campfire: a hero at full health is refused, so it keeps its one use for when it is hurt. A hero that used it gets
 * nowhere and is told nothing: its player sees ashes, and may only still have the button down from using it.
 */
public final class CampfireRule implements HoldRule {
    private final PlayerIds ids;

    public CampfireRule(PlayerIds ids) {
        this.ids = ids;
    }

    @Override
    public Step step(World world, Entity hero, Entity held) {
        if (used(hero, held)) return Step.RESTART;
        return hurt(hero) ? Step.COUNT : Step.REFUSE;
    }

    @Override
    public Txt refusal(Entity held) {
        return Txt.CAMPFIRE_FULL_HEALTH;
    }

    private boolean used(Entity hero, Entity campfire) {
        var usedBy = campfire.getComponent(CampfireComponent.class).orElseThrow().usedBy;
        return hero.getComponent(ClientConnectionComponent.class)
            .map(connection -> usedBy.contains(ids.of(connection.connectionId()))).orElse(true);
    }

    private static boolean hurt(Entity hero) {
        return hero.getComponent(HealthComponent.class).map(health -> health.current() < health.max()).orElse(false);
    }
}
