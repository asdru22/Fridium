package io.github.asdru22.fridium.level.castle;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.terrain.CastleDef;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.random.Seeds;

import java.util.SplittableRandom;

/**
 * Generates a castle from a {@link CastleDef} and a seed alone: where its rooms are ({@link CastleLayout}), what they
 * are built of ({@link CastlePlan}) and what they hold ({@link CastleHoldings}). Heroes appear in the first room, and
 * the door out is in the last. Each step rolls from its own part of the seed. Pure.
 */
public final class CastleGenerator {
    private CastleGenerator() {
    }

    /**
     * The level {@code seed} makes of {@code castle}: always the same one.
     */
    public static Level level(CastleDef castle, long seed) {
        var layout = CastleLayout.roll(castle, new SplittableRandom(Seeds.of(seed, "layout")));
        var plan = new CastlePlan(layout, new SplittableRandom(Seeds.of(seed, "plan")));
        var held = new CastleHoldings(castle, layout, plan, new SplittableRandom(Seeds.of(seed, "holdings")));

        var b = Level.builder(plan.width, plan.height);
        for (int f = 0; f < plan.width; f++) for (int g = 0; g < plan.height; g++) b.column(f, g, plan.column(f, g));
        b.mark(new Marker(MarkerKind.HERO, plan.start.f(), plan.start.g()));
        b.mark(new Marker(MarkerKind.DOOR, plan.door.f(), plan.door.g(), Level.PARSED_DOOR, plan.doorTurn));
        var pool = castle.garrison().mobs();
        b.pool(pool);
        for (var mob : held.mobs) b.mark(new Marker(MarkerKind.MOB, mob.f(), mob.g(), pool.name()));
        for (var chest : held.chests)
            b.mark(new Marker(MarkerKind.CHEST, chest.f(), chest.g(), LootTables.id(castle.chest())));
        return b.build();
    }
}
