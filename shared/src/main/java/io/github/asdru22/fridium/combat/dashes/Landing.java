package io.github.asdru22.fridium.combat.dashes;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.DashBlow;
import io.github.asdru22.fridium.combat.DashHits;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.StruckArea;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.abilities.DashUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape;

/**
 * Hits nobody on the way, then every foe within {@code reach} of where the dash ends, pushing each away from
 * there, and tells the dasher's {@link DashUpgrade}s. It strikes once, so it also reaches a foe still invulnerable from
 * somebody else's hit.
 *
 * @param reached whom the dash went for, ally or foe; null for a spot on the floor
 */
public record Landing(DashBlow blow, ReachShape reach, Entity reached) implements DashHits {
    /**
     * Seconds the circle of the area hit shows on the floor.
     */
    private static final float FLASH_SECONDS = 0.4f;

    @Override
    public void ended(World world, HitResolver hits, Entity self, DashComponent dash, Vector3 at) {
        int[] kills = {0};
        var middle = HitboxComponent.middle(self, at);
        world.eachEntity(HealthComponent.class, TransformComponent.class, (target, health, t) -> {
            if (!hits.canFollowUp(self, target) || !reach.reaches(HitboxComponent.of(target).gap(middle, t.pos))) return;
            var away = new Vector2(t.pos.x - at.x, t.pos.y - at.y);
            blow.followUp(hits, self, target, away.isZero() ? dash.dir : away);
            if (health.isDead()) kills[0]++;
        });
        hits.strikeBlocks(world, self, StruckArea.around(middle, reach));
        AreaFlash.spawn(world, at, reach.width(), AreaLook.DANGER, FLASH_SECONDS);
        // Whoever it hit may have hurt it back.
        if (!Combat.alive(self)) return;
        for (var upgrade : DashUpgrade.of(self)) upgrade.landed(world, self, reached, kills[0]);
    }
}
