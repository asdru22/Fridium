package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.combat.BossComponent;
import io.github.asdru22.fridium.components.render.BossBarComponent;
import io.github.asdru22.fridium.components.render.OverheadBarComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Which boss it is: its replica shows its health at the top of the window ({@link BossBarComponent}) and not over its head.
 */
final class BossField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(BossComponent.class).ifPresent(boss -> s.boss = boss.id());
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.boss == null || e.hasComponent(BossBarComponent.class)) return;
        e.addComponent(BossBarComponent.class, new BossBarComponent(Enemies.byId(b.boss)));
        e.removeComponent(OverheadBarComponent.class);
    }
}
