package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.render.DamagePopupComponent;
import io.github.asdru22.fridium.components.render.DamagePopupLinkComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Optional;

/**
 * Client-side damage numbers, as {@link DamagePopupComponent} entities that
 * {@link io.github.asdru22.fridium.systems.render.DamagePopupSystem} updates and draws.
 */
public final class DamagePopups {
    private DamagePopups() {
    }

    /**
     * Shows {@code hit} above {@code target}: added to its newest popup while that one still merges, else in a new
     * one. Spawns an entity, so call it outside {@link World} iteration.
     */
    public static void show(World world, Entity target, Hit hit) {
        var link = target.getOrAdd(DamagePopupLinkComponent.class, DamagePopupLinkComponent::new);
        var popup = Optional.ofNullable(link.popup)
            .filter(DamagePopupComponent::merging)
            .orElseGet(() -> {
                var p = new DamagePopupComponent(target);
                world.spawn().addComponent(DamagePopupComponent.class, p);
                link.popup = p;
                return p;
            });
        popup.add(hit);
    }
}
