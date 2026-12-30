package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.inventory.CoinComponent;
import io.github.asdru22.fridium.components.inventory.ItemComponent;
import io.github.asdru22.fridium.components.level.PlacedComponent;
import io.github.asdru22.fridium.components.net.OwnerComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SavedItem;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * What lived and lay in a room when it was last taken ({@link #of}): each living mob of the map's markers, where it stood
 * and how hurt it was, and each item and coin pile on the floor, with whose it is. A match built from it spawns this in
 * place of what the markers say, so a reload finds the room as the party left it. Not kept: projectiles, effects and
 * aggro (mobs wake up calm), and mobs that came from no marker; heroes take their pets and totems with them.
 *
 * @param mobs living mobs, each by the tile of the marker it came from
 * @param loot items and coins on the floor
 */
record RoomContents(List<Mob> mobs, List<Loot> loot) {
    RoomContents {
        mobs = List.copyOf(mobs);
        loot = List.copyOf(loot);
    }

    /**
     * What lives and lies in {@code world} now.
     */
    static RoomContents of(World world) {
        var mobs = new ArrayList<Mob>();
        world.eachEntity(PlacedComponent.class, HealthComponent.class, (e, from, health) -> {
            if (!(from.as() instanceof Marker marker) || marker.kind() != MarkerKind.MOB
                || e.hasComponent(DyingComponent.class) || health.isDead()) return;
            e.getComponent(TransformComponent.class).ifPresent(at -> mobs.add(new Mob(
                LevelState.Tile.of(from.as()), new Vector3(at.pos), health.current() / health.max())));
        });
        var loot = new ArrayList<Loot>();
        world.eachEntity(ItemComponent.class, TransformComponent.class, (e, item, at) -> {
            if (!item.taken) loot.add(new Loot(marker(e), new Vector3(at.pos), item.item, 0, owner(e)));
        });
        world.eachEntity(CoinComponent.class, TransformComponent.class, (e, coins, at) -> {
            if (!coins.taken) loot.add(new Loot(null, new Vector3(at.pos), null, coins.amount, owner(e)));
        });
        return new RoomContents(mobs, loot);
    }

    private static LevelState.Tile marker(Entity e) {
        return e.getComponent(PlacedComponent.class).map(placed -> LevelState.Tile.of(placed.as())).orElse(null);
    }

    private static String owner(Entity e) {
        return e.getComponent(OwnerComponent.class).map(OwnerComponent::playerId).orElse(null);
    }

    /**
     * The living mob of {@code marker}, if it lived when the room was taken.
     */
    Optional<Mob> mob(Marker marker) {
        var tile = LevelState.Tile.of(marker);
        return mobs.stream().filter(m -> m.marker().equals(tile)).findFirst();
    }

    /**
     * What {@code saved} kept.
     *
     * @throws IllegalArgumentException for an item id that no item has
     */
    static RoomContents restore(GameSave.SavedContents saved) {
        var mobs = Arrays.stream(saved.mobs).map(m -> new Mob(new LevelState.Tile(m.marker.f, m.marker.g),
            new Vector3(m.f, m.g, m.h), m.health)).toList();
        var loot = Arrays.stream(saved.loot).map(l -> new Loot(
            l.marker == null ? null : new LevelState.Tile(l.marker.f, l.marker.g), new Vector3(l.f, l.g, l.h),
            l.item == null ? null : l.item.toItem(), l.coins, l.owner)).toList();
        return new RoomContents(mobs, loot);
    }

    GameSave.SavedContents toSave() {
        var saved = new GameSave.SavedContents();
        saved.mobs = mobs.stream().map(m -> {
            var mob = new GameSave.SavedMob();
            mob.marker = m.marker().toSave();
            mob.f = m.at().x;
            mob.g = m.at().y;
            mob.h = m.at().z;
            mob.health = m.health();
            return mob;
        }).toArray(GameSave.SavedMob[]::new);
        saved.loot = loot.stream().map(l -> {
            var lying = new GameSave.SavedLoot();
            lying.marker = l.marker() == null ? null : l.marker().toSave();
            lying.f = l.at().x;
            lying.g = l.at().y;
            lying.h = l.at().z;
            lying.item = l.item() == null ? null : SavedItem.of(l.item(), null);
            lying.coins = l.coins();
            lying.owner = l.owner();
            return lying;
        }).toArray(GameSave.SavedLoot[]::new);
        return saved;
    }

    /**
     * A living mob of the map.
     *
     * @param marker the tile of the marker it came from, which says which mob it is ({@link LevelState#rng})
     * @param at     where it stood, in tile space
     * @param health its share of its max health, above 0, up to 1
     */
    record Mob(LevelState.Tile marker, Vector3 at, double health) {
    }

    /**
     * An item or a coin pile on the floor.
     *
     * @param marker the tile of the {@link MarkerKind#ITEM} marker it came from, so taking it is recorded; null for
     *               one that came from no marker
     * @param at     where it lay, in tile space
     * @param item   the item, or null for coins
     * @param coins  how many coins, for a pile
     * @param owner  the id of the only player who sees and takes it, or null for anyone
     */
    record Loot(LevelState.Tile marker, Vector3 at, ItemInstance item, int coins, String owner) {
    }
}
