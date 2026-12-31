package io.github.asdru22.fridium.level;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.BlockHits;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.StruckArea;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.behaviour.BlockBehaviour;
import io.github.asdru22.fridium.content.blocks.behaviour.BlockContext;
import io.github.asdru22.fridium.content.blocks.behaviour.Charged;
import io.github.asdru22.fridium.content.blocks.behaviour.StoodOn;
import io.github.asdru22.fridium.content.blocks.behaviour.Struck;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

/**
 * Server side: tells the blocks of a level in play what happens to them, and does what their
 * {@link BlockBehaviour behaviours} ask for. It never asks which block it is. All of it is safe while iterating the
 * world: blocks change through the {@link LevelChanger}, and what drops waits in the {@link Drops}.
 */
public final class BlockEvents implements BlockHits {
    private final Level level;
    private final LevelChanger changer;
    private final StruckTiles struck;
    private final IntSupplier tick;
    private final Drops drops;

    /**
     * For {@code level}, which {@code changer} changes and {@code struck} follows. {@code tick} is the server's one.
     */
    public BlockEvents(Level level, LevelChanger changer, StruckTiles struck, IntSupplier tick, Drops drops) {
        this.level = level;
        this.changer = changer;
        this.struck = struck;
        this.tick = tick;
        this.drops = drops;
    }

    @Override
    public void struck(World world, HitResolver hits, Entity hero, StruckArea area) {
        var hit = new ArrayList<Placed>();
        for (var tile : struck.now()) for (var block : blocks(world, hits, tile.x, tile.y))
            if (!block.behaviours(Struck.class).isEmpty() && area.reaches(block.feet(), block.body())) hit.add(block);
        // From the top, as one that breaks takes those on it along: each is struck before it goes.
        for (var block : hit.reversed())
            for (var behaviour : block.behaviours(Struck.class)) if (block.stands()) behaviour.struck(block, hero);
    }

    @Override
    public boolean charged(World world, HitResolver hits, Entity mob, GridPoint2 tile) {
        boolean broke = false;
        if (!level.inside(tile.x, tile.y)) return false;
        for (var block : blocks(world, hits, tile.x, tile.y))
            for (var behaviour : block.behaviours(Charged.class)) if (block.stands()) broke |= behaviour.charged(block, mob);
        return broke;
    }

    /**
     * {@code who} is at {@code feet}: tells the block under the middle of it, if it stands on one, and what lies flat
     * there.
     */
    public void stoodOn(World world, HitResolver hits, Entity who, Vector3 feet) {
        int f = Ground.tile(feet.x), g = Ground.tile(feet.y);
        if (!level.inside(f, g)) return;
        for (var block : blocks(world, hits, f, g)) {
            if (Math.abs(block.top() - feet.z) > 2 * Collision.EPSILON) continue;
            for (var behaviour : block.behaviours(StoodOn.class)) if (block.stands()) behaviour.stoodOn(block, who);
        }
    }

    /**
     * Every block of tile (f, g), bottom first.
     */
    private List<Placed> blocks(World world, HitResolver hits, int f, int g) {
        var placed = new ArrayList<Placed>();
        float h = 0;
        for (var state : level.column(f, g)) {
            placed.add(new Placed(world, hits, state, new GridPoint2(f, g), placed.size(), h));
            h += state.block().height();
        }
        return placed;
    }

    /**
     * What blocks drop, to be spawned once nobody goes through the world any more.
     */
    @FunctionalInterface
    public interface Drops {
        /**
         * {@code coins} for each player, at {@code at}.
         */
        void coins(CoinDrop coins, Vector3 at);
    }

    /**
     * A block in the level.
     */
    private final class Placed implements BlockContext {
        private final World world;
        private final HitResolver hits;
        private final BlockState state;
        private final GridPoint2 tile;
        /**
         * How many blocks are under it.
         */
        private final int index;
        /**
         * Of its bottom, in blocks.
         */
        private final float height;

        Placed(World world, HitResolver hits, BlockState state, GridPoint2 tile, int index, float height) {
            this.world = world;
            this.hits = hits;
            this.state = state;
            this.tile = tile;
            this.index = index;
            this.height = height;
        }

        <T extends BlockBehaviour> List<T> behaviours(Class<T> heard) {
            return state.block().behaviours(heard);
        }

        /**
         * How large it is for what strikes it.
         */
        Hitbox body() {
            return new Hitbox(state.block().shape().half(), top() - height);
        }

        Vector3 feet() {
            return new Vector3(tile.x, tile.y, height);
        }

        /**
         * Where one stands on it: at its very foot if it is flat.
         */
        float top() {
            var block = state.block();
            return height + (block.flat() ? 0 : block.shape().top());
        }

        /**
         * Whether it is still there: something it or another block did may have taken it away.
         */
        boolean stands() {
            var column = level.column(tile.x, tile.y);
            return index < column.size() && column.get(index) == state;
        }

        @Override
        public int tick() {
            return tick.getAsInt();
        }

        @Override
        public boolean breaks() {
            if (index == 0 || !stands()) return false;
            return changer.change(world, new TileChange(tile.x, tile.y, level.column(tile.x, tile.y).subList(0, index)));
        }

        @Override
        public void coins(CoinDrop coins) {
            drops.coins(coins, feet());
        }

        @Override
        public boolean hurts(Entity who, double share) {
            var health = who.getComponent(HealthComponent.class);
            if (health.isEmpty() || !hits.canHit(null, who)) return false;
            // Without frames, so it saves nobody from the next blow of a foe.
            hits.followUp(null, who, new Hit(health.get().max() * share, false, Hit.Kind.MELEE).ignoring(1),
                new Vector2(), 0);
            return true;
        }
    }
}
