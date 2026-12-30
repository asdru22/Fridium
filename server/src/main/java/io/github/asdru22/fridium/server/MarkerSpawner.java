package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.ai.CampComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.content.progression.MobGrowth;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Coin;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.level.MobCamps;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Fills a new {@link Match}'s world with what its map places, as the {@link LevelRecorder} says the room is: the mobs
 * and items of its markers, or, in a room kept before, what lived and lay there ({@link RoomContents}), and its props, each
 * by its {@link PropSpawner}. Nothing ever happens to a prop that its spawner does not know, so those always come from the
 * map.
 */
final class MarkerSpawner {
    private final World world;
    private final Level level;
    private final LevelRecorder recorder;
    private final PropSpawners props;
    private final PlayerIds ids;
    private final PartySize size;
    private final MobGrowth growth;
    private final LootPlace loot;
    /**
     * The camp of each mob marker, one for all markers of a camp, filled as its mobs spawn.
     */
    private final Map<Marker, CampComponent> camps = new HashMap<>();

    /**
     * Spawns into {@code world} what the level of {@code place} has, private loot belonging to players as {@code ids} says, with
     * mobs grown by {@code growth} and as tough and able as {@code size} makes them, and items of the
     * level its {@link Place#loot} has.
     */
    MarkerSpawner(World world, Place place, LevelRecorder recorder, PlayerIds ids, PartySize size, MobGrowth growth) {
        this.world = world;
        this.level = place.level();
        this.props = new PropSpawners(world, place, recorder, ids);
        this.recorder = recorder;
        this.ids = ids;
        this.size = size;
        this.growth = growth.tougher(size.mobHealth());
        this.loot = place.loot();
        var mobs = level.markers(MarkerKind.MOB);
        for (var at : mobs) if (!camps.containsKey(at)) {
            var camp = new CampComponent(new ArrayList<>());
            for (var mate : MobCamps.around(at, mobs)) camps.put(mate, camp);
        }
    }

    void spawn() {
        var kept = recorder.contents();
        if (kept.isPresent()) spawnKept(kept.get());
        else {
            for (var at : level.markers(MarkerKind.MOB)) if (!recorder.gone(at)) spawnMob(at);
            for (var at : level.markers(MarkerKind.ITEM)) if (!recorder.gone(at))
                placed(at, Item.spawn(world, ItemInstance.plain(Items.get(at.ref()), loot.level()), at.f(), at.g()));
        }
        for (var at : level.props()) for (var e : props.spawn(at)) placed(at, e);
    }

    /**
     * The mob {@code at} rolls, on its marker.
     */
    private Entity spawnMob(Marker at) {
        var mob = EnemySpawner.spawn(world, level.pool(at.ref()).roll(recorder.mobRoll(at)), at.f(), at.g(),
            growth, size.mobAbilities());
        placed(at, mob);
        var camp = camps.get(at);
        camp.mobs().add(mob);
        mob.addComponent(CampComponent.class, camp);
        return mob;
    }

    /**
     * Spawns what lived and lay in the room when it was kept, in place of what its markers say: each living mob where
     * it stood with the health it had, each item and coin pile where it lay, the player's it was. A mob or item whose
     * marker the map no longer has is lost.
     */
    private void spawnKept(RoomContents kept) {
        for (var at : level.markers(MarkerKind.MOB)) if (!recorder.gone(at)) kept.mob(at).ifPresent(mob -> {
            var e = spawnMob(at);
            e.getComponent(TransformComponent.class).ifPresent(t -> t.pos.set(mob.at()));
            e.getComponent(HealthComponent.class).ifPresent(h -> h.set(h.max() * mob.health()));
        });
        var items = new HashMap<LevelState.Tile, Marker>();
        for (var at : level.markers(MarkerKind.ITEM)) if (!recorder.gone(at)) items.put(LevelState.Tile.of(at), at);
        for (var lying : kept.loot()) {
            var at = lying.at();
            Marker marker = null;
            if (lying.marker() != null) {
                marker = items.get(lying.marker());
                if (marker == null) continue;
            }
            var e = lying.item() == null ? Coin.spawn(world, lying.coins(), at.x, at.y, at.z)
                : Item.spawn(world, lying.item(), at.x, at.y, at.z);
            if (lying.owner() != null) Item.owned(e, lying.owner(), ids);
            if (marker != null) recorder.mark(marker, e);
        }
    }

    /**
     * Grounds {@code e} and has the recorder mark it with {@code thing}, which it is on the map.
     */
    private void placed(Placed thing, Entity e) {
        recorder.mark(thing, Grounding.ground(level, e));
    }
}
