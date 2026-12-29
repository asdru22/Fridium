package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.combat.Healing;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.level.CampfireComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.Campfire;

/**
 * What the campfires of one {@link Match} do: heal each hero once, for good. Tick thread only.
 */
final class Campfires {
    private final Healing healing;
    private final LevelRecorder recorder;
    private final PlayerIds ids;

    Campfires(Healing healing, LevelRecorder recorder, PlayerIds ids) {
        this.healing = healing;
        this.recorder = recorder;
        this.ids = ids;
    }

    /**
     * {@code hero} held {@code fire} long enough: it gets back {@link Campfire#HEAL} of its max health, credited to
     * nobody, and the fire is out for its player. Where nothing heals, such as in a lobby whose time stands still, the
     * fire keeps burning for it.
     */
    void held(Entity hero, Entity fire) {
        var uid = hero.getComponent(ClientConnectionComponent.class).map(c -> ids.of(c.connectionId())).orElse(null);
        var health = hero.getComponent(HealthComponent.class).orElse(null);
        if (uid == null || health == null) return;
        double before = health.current();
        healing.heal(null, hero, health.max() * Campfire.HEAL);
        if (health.current() <= before) return;
        fire.getComponent(CampfireComponent.class).orElseThrow().usedBy.add(uid);
        recorder.warmed(fire, uid);
        Log.info("Server", "A campfire healed the hero on connection "
            + hero.getComponent(ClientConnectionComponent.class).orElseThrow().connectionId());
    }
}
