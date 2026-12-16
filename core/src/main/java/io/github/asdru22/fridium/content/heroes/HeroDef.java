package io.github.asdru22.fridium.content.heroes;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;
import java.util.function.BiConsumer;

/**
 * What makes one {@link HeroClass} its own character: data only, built into an entity by
 * {@link io.github.asdru22.fridium.entities.Hero#spawn}. Everything every hero shares, such as walking and aiming, is
 * there, not here.
 *
 * @param heroClass  the class a player picks to get it
 * @param look       the strip of {@code characters/} clients draw it with
 * @param cursor     the {@code ui/} sprite its player aims with, centred on the mouse
 * @param stats      starting stats before items and skills
 * @param attackKind kind of hit its basic attack lands
 * @param attack     adds the component that makes its left click attack, given the hero and its inventory, whose weapon
 *                   it may read
 */
public record HeroDef(HeroClass heroClass, SpriteRef look, SpriteRef cursor, Map<Stat, Double> stats, Hit.Kind attackKind,
                      BiConsumer<Entity, InventoryComponent> attack) {
    /**
     * A hero that registers itself in {@link Heroes}, so only call it for a constant there.
     */
    static HeroDef of(HeroClass heroClass, SpriteRef look, SpriteRef cursor, Map<Stat, Double> stats, Hit.Kind attackKind,
                      BiConsumer<Entity, InventoryComponent> attack) {
        return Heroes.REGISTRY.register(new HeroDef(heroClass, look, cursor, stats, attackKind, attack));
    }

    /**
     * A fresh {@link StatsComponent} with {@link #stats}: stats belong to one hero, so each spawn gets its own.
     */
    public StatsComponent newStats() {
        var result = new StatsComponent();
        stats.forEach(result::with);
        return result;
    }
}
