package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.ability.ArtefactCooldownComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Seconds before a hero may use its artefact again, and the whole cooldown: the wipe over the HUD's artefact slot, so
 * it follows the server.
 */
final class ArtefactCooldownField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(ArtefactCooldownComponent.class).ifPresent(c -> {
            s.artefactLeft = c.left;
            s.artefactCooldown = c.total;
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.artefactCooldown <= 0) {
            e.removeComponent(ArtefactCooldownComponent.class);
            return;
        }
        var c = e.getOrAdd(ArtefactCooldownComponent.class, ArtefactCooldownComponent::new);
        c.total = b.artefactCooldown;
        // Interpolated within one use, so the wipe turns smoothly; a new use starts from the newer state.
        c.left = a.artefactCooldown == b.artefactCooldown && a.artefactLeft >= b.artefactLeft
            ? a.artefactLeft + (b.artefactLeft - a.artefactLeft) * alpha
            : b.artefactLeft;
    }
}
