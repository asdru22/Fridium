package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.ai.CampComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.content.progression.MobGrowth;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Campfire;
import io.github.asdru22.fridium.entities.Chest;
import io.github.asdru22.fridium.entities.Coin;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.entities.Npc;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.level.BossMarkers;
import io.github.asdru22.fridium.level.MobCamps;
import io.github.asdru22.fridium.server.route.Exit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Fills a new {@link Match}'s world from its level's markers, as the {@link LevelRecorder} says the room is: mobs,
 * items, chests and doors, or, in a room kept before, what lived and lay there ({@link RoomContents}).
 */
final class MarkerSpawner {
    private final World world;
    private final Level level;
    private final LevelRecorder recorder;
    private final PlayerIds ids;
    private final PartySize size;
    private final MobGrowth growth;
    private final LootPlace loot;
    /**
     * The camp of each mob marker, one for all markers of a camp, filled as its mobs spawn.
     */
    private final Map<Marker, CampComponent> camps = new HashMap<>();

    /**
     * Spawns into {@code world} what {@code level} places, private loot belonging to players as {@code ids} says, with
     * mobs grown by {@code growth} and as tough and able as {@code size} makes them, and items of the level
     * {@code loot} has.
     */
    MarkerSpawner(World world, Level level, LevelRecorder recorder, PlayerIds ids, PartySize size,
                  MobGrowth growth, LootPlace loot) {
        this.world = world;
        this.level = level;
        this.recorder = recorder;
        this.ids = ids;
        this.size = size;
        this.growth = growth.tougher(size.mobHealth());
        this.loot = loot;
        var mobs = level.markers(MarkerKind.MOB);
        for (var at : mobs) if (!camps.containsKey(at)) {
            var camp = new CampComponent(new ArrayList<>());
            for (var mate : MobCamps.around(at, mobs)) camps.put(mate, camp);
        }
    }

    /**
     * Spawns everything, with a door on each marker of {@code doors} as its exit says.
     */
    void spawn(Map<Marker, Exit> doors) {
        var kept = recorder.contents();
        if (kept.isPresent()) spawnKept(kept.get());
        else {
            for (var at : level.markers(MarkerKind.MOB)) if (!recorder.gone(at)) spawnMob(at);
            for (var at : level.markers(MarkerKind.ITEM)) if (!recorder.gone(at))
                placed(at, Item.spawn(world, ItemInstance.plain(Items.get(at.ref()), loot.level()), at.f(), at.g()));
        }
        var bosses = BossMarkers.of(level);
        for (var at : level.markers(MarkerKind.CHEST))
            placed(at, Chest.spawn(world, LootTables.get(at.ref()), bosses, at.f(), at.g()));
        spawnCampfires();
        doors.forEach((at, exit) -> Grounding.ground(level, Door.spawn(world, exit.to(), exit.way().look,
            exit.way().opens, at.f(), at.g(), Door.facing(at.turn()))));
    }

    /**
     * Spawns the level's NPCs. Always as the map says, as chests: nothing ever happens to one. Where there is a boss
     * they come only once it is dead.
     */
    void spawnNpcs() {
        var bosses = BossMarkers.of(level);
        for (var at : level.markers(MarkerKind.NPC))
            placed(at, Npc.spawn(world, Npcs.get(at.ref()), bosses, at.f(), at.g()));
    }

    /**
     * A campfire on each of its markers, out for those it healed.
     */
    private void spawnCampfires() {
        for (var at : level.markers(MarkerKind.CAMPFIRE))
            for (var e : Campfire.spawn(world, recorder.warmedAt(at), ids, at.f(), at.g())) placed(at, e);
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
     * Grounds {@code e} and has the recorder mark it with {@code marker}, which it came from.
     */
    private void placed(Marker marker, Entity e) {
        recorder.mark(marker, Grounding.ground(level, e));
    }
}
