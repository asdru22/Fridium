package io.github.asdru22.fridium.looks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.render.DamagePopupComponent;
import io.github.asdru22.fridium.components.render.DamagePopupLinkComponent;
import io.github.asdru22.fridium.components.render.PopupStyle;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Optional;

/**
 * Client-side damage and heal numbers, as {@link DamagePopupComponent} entities that
 * {@link io.github.asdru22.fridium.systems.render.hud.DamagePopupSystem} updates and draws.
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
        link.popup = merged(world, target, link.popup, PopupStyle.DAMAGE);
        link.popup.add(hit);
    }

    /**
     * Like {@link #show} for health given back: heals only merge with heals.
     */
    public static void showHeal(World world, Entity target, double amount) {
        var link = target.getOrAdd(DamagePopupLinkComponent.class, DamagePopupLinkComponent::new);
        link.healPopup = merged(world, target, link.healPopup, PopupStyle.HEAL);
        link.healPopup.heal(amount);
    }

    private static DamagePopupComponent merged(World world, Entity target, DamagePopupComponent newest, PopupStyle style) {
        return Optional.ofNullable(newest)
            .filter(p -> p.clock.merging())
            .orElseGet(() -> {
                var p = new DamagePopupComponent(target, style);
                world.spawn().addComponent(DamagePopupComponent.class, p);
                return p;
            });
    }
}
