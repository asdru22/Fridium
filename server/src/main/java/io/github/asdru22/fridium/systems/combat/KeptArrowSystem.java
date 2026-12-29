package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Credit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.KeptArrows;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.StuckArrowsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.RainUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Reach;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Server side: the arrows of Rain Shots that landed ({@link KeptArrows}). Of those in the ground each hero has
 * {@link #MOST} at most, the oldest going first, and its {@link RainUpgrade}s hear which ones it walks over. Those in a
 * foe ({@link StuckArrowsComponent}) fall out in time or burst, which the upgrades hear too, and show as
 * {@link Effects#PINCUSHION}. Add it right after {@link ProjectileSystem}, which lands them.
 */
public final class KeptArrowSystem implements GameSystem {
    /**
     * Arrows of one hero that lie on the ground at once, which keeps snapshots small.
     */
    private static final int MOST = 40;
    /**
     * How near its feet an arrow must be for a hero to walk over it: one stuck low in a wall counts.
     */
    private static final Reach.Range WALK = new Reach.Range(0.6f, 1);

    private final HitResolver hits;
    private final List<Pile> piles = new ArrayList<>();
    /**
     * What bursts this tick, once iteration ends.
     */
    private final List<Runnable> bursts = new ArrayList<>();

    public KeptArrowSystem(HitResolver hits) {
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(ProjectileComponent.class, TransformComponent.class, (e, p, t) -> {
            if (p.kept && !p.flying()) pile(p.shooter).add(new Lying(e, p, t));
        });
        for (var pile : piles) thin(world, pile.arrows);
        if (!piles.isEmpty()) world.eachEntity(AbilitiesComponent.class, TransformComponent.class, (hero, abilities, t) -> {
            if (Combat.alive(hero)) walk(hero, t);
        });
        piles.clear();

        world.eachEntity(StuckArrowsComponent.class, (foe, stuck) -> {
            stuck.bunches.removeIf(bunch -> {
                if (bunch.bursting) bursts.add(() -> {
                    for (var upgrade : RainUpgrade.of(bunch.by)) upgrade.burst(world, hits, bunch.by, foe);
                });
                else bunch.left -= delta;
                return bunch.bursting || bunch.left <= 0;
            });
            show(foe, stuck);
            if (stuck.bunches.isEmpty()) foe.removeComponent(StuckArrowsComponent.class);
        });
        bursts.forEach(Runnable::run);
        bursts.clear();
    }

    /**
     * The arrows of {@code hero} on the ground, whichever body of it shot them.
     */
    private List<Lying> pile(Entity hero) {
        for (var pile : piles) if (Credit.sameHero(pile.hero, hero)) return pile.arrows;
        var pile = new Pile(hero, new ArrayList<>());
        piles.add(pile);
        return pile.arrows;
    }

    /**
     * Takes the oldest of {@code arrows} away until no more than {@link #MOST} are left.
     */
    private static void thin(World world, List<Lying> arrows) {
        if (arrows.size() <= MOST) return;
        arrows.sort(Comparator.comparingDouble(lying -> lying.arrow.stuck));
        var tooMany = arrows.subList(MOST, arrows.size());
        for (var lying : tooMany) world.despawn(lying.entity);
        tooMany.clear();
    }

    private void walk(Entity hero, TransformComponent t) {
        var upgrades = RainUpgrade.of(hero);
        if (upgrades.isEmpty()) return;
        for (var pile : piles) {
            if (!Credit.sameHero(pile.hero, hero)) continue;
            for (var lying : pile.arrows)
                if (Reach.within(t.pos, lying.at.pos, WALK))
                    for (var upgrade : upgrades) upgrade.walkedOver(hero, lying.arrow);
        }
    }

    /**
     * Makes the icon under {@code foe} say how many arrows the hero with the most of them has in it.
     */
    private static void show(Entity foe, StuckArrowsComponent stuck) {
        var most = stuck.bunches.stream().max(Comparator.comparingInt(bunch -> bunch.count)).orElse(null);
        foe.getComponent(EffectsComponent.class).ifPresent(effects -> foe.getComponent(StatsComponent.class)
            .ifPresent(stats -> {
                if (effects.power(Effects.PINCUSHION) == (most == null ? 0 : most.count)) return;
                // Given again it would keep the higher number.
                effects.end(stats, Effects.PINCUSHION);
                if (most != null) effects.apply(stats, Effects.PINCUSHION, most.left, most.count);
            }));
    }

    /**
     * An arrow in the ground.
     */
    private record Lying(Entity entity, ProjectileComponent arrow, TransformComponent at) {
    }

    /**
     * Those of one hero.
     */
    private record Pile(Entity hero, List<Lying> arrows) {
    }
}
