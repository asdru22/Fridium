package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * A hero's running cooldowns, abilities and artefact slots alike, each with the seconds it has left and lasts in all:
 * the wipes over the HUD's artefact slots, so they follow the server. Only heroes have them.
 */
final class CooldownsField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(CooldownsComponent.class).map(c -> c.cooldowns).filter(c -> !c.running().isEmpty())
            .ifPresent(c -> {
                s.cooldowns = c.running().toArray(String[]::new);
                s.cooldownLeft = new float[s.cooldowns.length];
                s.cooldownTotal = new float[s.cooldowns.length];
                for (int i = 0; i < s.cooldowns.length; i++) {
                    s.cooldownLeft[i] = c.left(s.cooldowns[i]);
                    s.cooldownTotal[i] = c.total(s.cooldowns[i]);
                }
            });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.cooldowns == null) {
            e.removeComponent(CooldownsComponent.class);
            return;
        }
        var c = e.getOrAdd(CooldownsComponent.class, CooldownsComponent::new).cooldowns;
        c.clear();
        for (int i = 0; i < b.cooldowns.length; i++) {
            float left = b.cooldownLeft[i], total = b.cooldownTotal[i];
            int j = indexOf(a.cooldowns, b.cooldowns[i]);
            // Interpolated within one use, so the wipe turns smoothly; a new use starts from the newer state.
            if (j >= 0 && a.cooldownTotal[j] == total && a.cooldownLeft[j] >= left)
                left = a.cooldownLeft[j] + (left - a.cooldownLeft[j]) * alpha;
            c.set(b.cooldowns[i], left, total);
        }
    }

    private static int indexOf(String[] ids, String id) {
        if (ids == null) return -1;
        for (int i = 0; i < ids.length; i++) if (ids[i].equals(id)) return i;
        return -1;
    }
}
