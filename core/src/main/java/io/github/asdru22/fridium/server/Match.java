package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.combat.Belongings;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.level.TombstoneComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.components.ai.RoamComponent;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.content.items.WarriorWeapons;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.entities.Chest;
import io.github.asdru22.fridium.entities.Coin;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.entities.Tombstone;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.PlayerIds;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.server.route.RoomId;
import io.github.asdru22.fridium.systems.level.MobClearSystem;
import io.github.asdru22.fridium.systems.hold.HoldSystem;
import io.github.asdru22.fridium.systems.ability.AreaFlashSystem;
import io.github.asdru22.fridium.systems.ability.ArrowRainSystem;
import io.github.asdru22.fridium.systems.ability.ArtefactSystem;
import io.github.asdru22.fridium.systems.ability.CooldownSystem;
import io.github.asdru22.fridium.systems.ability.DashSystem;
import io.github.asdru22.fridium.systems.ability.ManaSystem;
import io.github.asdru22.fridium.systems.ability.TotemSystem;
import io.github.asdru22.fridium.systems.ai.AggroSystem;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.ai.LeashSystem;
import io.github.asdru22.fridium.systems.ai.RoamSystem;
import io.github.asdru22.fridium.systems.animation.AnimationSystem;
import io.github.asdru22.fridium.systems.combat.*;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;
import io.github.asdru22.fridium.systems.inventory.ChestSystem;
import io.github.asdru22.fridium.systems.inventory.CoinPickupSystem;
import io.github.asdru22.fridium.systems.inventory.MobLootSystem;
import io.github.asdru22.fridium.systems.progression.XpRewardSystem;
import io.github.asdru22.fridium.systems.inventory.PickupSystem;
import io.github.asdru22.fridium.systems.net.SnapshotSystem;
import io.github.asdru22.fridium.systems.physics.FacingSystem;
import io.github.asdru22.fridium.systems.physics.HopSystem;
import io.github.asdru22.fridium.systems.physics.MovementStatsSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * One level being played: its {@link World}, with every server system, and the players in it with their heroes. Mobs,
 * items and chests appear at the level's markers when it is made, or, in a room {@link #capture kept} before, what
 * lived and lay there then ({@link RoomContents}); each player's hero once it {@link #enter enters}.
 * Players join and leave one at a time; a door ({@link #takeCrossings}) takes them all to the next match, keeping
 * their {@link HeroSheet}s, as {@link Matches} keeps the party in one match. A match the party left stays as it is,
 * not ticked, until the party comes back ({@link Matches}): nothing of the party stays behind in it, and entering it
 * again spawns nothing from its markers. Messages "to everyone" reach only this match's players
 * ({@link MatchOutbox}).
 * <p>
 * In the lobby a dead hero comes back, time stands still for heroes ({@link TimeStoppedComponent}), and nothing counts for the game's {@link GameRecord}. Anywhere else a dead hero
 * stays dead, its player keeping its sheet with no body and watching the others, until a teammate holds the button on
 * its grave ({@link HoldSystem}); whether the game is over is for {@link Matches} to say. Tick thread only.
 */
final class Match {
    /**
     * Tiles from its hero a dropped item lands, within {@link Item#REACH}.
     */
    private static final float DROP_DISTANCE = 1.5f;
    private final Outbox outbox;
    /**
     * For rolls that need not come out the same again: combat, roaming, XP, mob loot.
     */
    private final SplittableRandom rng;
    private final Level level;
    /**
     * Which room of the run {@link #level} is, for graves, and where its doors lead.
     */
    private final Place place;
    /**
     * Records what happens for good to what the map placed, and rolls what must roll the same again.
     */
    private final LevelRecorder recorder;
    /**
     * Every player in the match by connection id, dead or alive; {@link #enter} and {@link #leave} change it.
     */
    private final IntMap<Player> players = new IntMap<>();
    /**
     * Whose loot is whose: the id of the player on each connection, so loot stays its player's on a new connection.
     */
    private final PlayerIds ids = connection -> {
        var player = players.get(connection);
        return player == null ? null : player.uid;
    };
    /**
     * What each client message about play does, by connection id.
     */
    private final MessageHandlers<Integer> handlers = new MessageHandlers<Integer>()
        .on(Protocol.Input.class, this::input)
        .on(Protocol.UnlockSkill.class, (id, m) -> unlockSkill(id, m.id))
        .on(Protocol.MoveItem.class, (id, m) -> moveItem(id, m.from, m.to))
        .on(Protocol.Interact.class, (id, m) -> interact(id, m.id))
        .on(Protocol.SellItem.class, (id, m) -> sell(id, m.cell))
        .on(Protocol.DropItem.class, (id, m) -> drop(id, m.cell));
    private final World world;
    private final SnapshotSystem snapshots;
    private final PickupSystem pickups;
    private final ChestSystem chests;
    /**
     * Players who opened a door this tick, until {@link Matches} moves them.
     */
    private final List<Crossing> crossings = new ArrayList<>();
    /**
     * The grave standing for each dead player in the match whose hero died in this room ({@link #placeGraves}).
     */
    private final Map<Player, Entity> tombstones = new IdentityHashMap<>();
    /**
     * Graves held long enough this tick ({@link HoldSystem}), whose heroes come back once the systems are done
     * ({@link #reviveHeld}).
     */
    private final List<Entity> revives = new ArrayList<>();
    /**
     * Whether this is the lobby, where heroes respawn and nothing is recorded.
     */
    private final boolean lobby;
    /**
     * Where the game's statistics go; a throwaway one in the lobby.
     */
    private final GameRecord record;
    private int joined;
    /**
     * Whether a hero died for good or came back at its grave since {@link #takeSaveDue} last asked.
     */
    private boolean lifeChanged;

    /**
     * A match at {@code place}, as {@code state} left it, sending through {@code outbox} to its players only,
     * reporting to {@code record} unless it is the {@code lobby}. A door opens only with every living hero near it
     * ({@link io.github.asdru22.fridium.systems.hold.DoorRule}).
     */
    Match(Place place, LevelState state, Outbox outbox, SplittableRandom rng, GameRecord record, boolean lobby) {
        this.place = place;
        this.level = place.level();
        this.rng = rng;
        recorder = new LevelRecorder(state, rng);
        this.outbox = new MatchOutbox(outbox, players);
        this.lobby = lobby;
        this.record = lobby ? new GameRecord() : record;
        var nav = NavGrid.of(level);
        snapshots = new SnapshotSystem(this.outbox);
        pickups = new PickupSystem(this::pickedUp);
        chests = new ChestSystem(this::chestRolls, ids, (connection, chest) ->
            player(connection).ifPresent(player -> recorder.opened(chest, player.uid)));
        var holds = new HoldSystem(new HoldSystem.Listener() {
            @Override
            public void done(Entity hero, Entity held) {
                held.getComponent(DoorComponent.class).ifPresent(door -> hero
                    .getComponent(ClientConnectionComponent.class)
                    .ifPresent(c -> crossings.add(new Crossing(c.connectionId(), door.to))));
                if (held.hasComponent(TombstoneComponent.class)) revives.add(held);
            }

            @Override
            public void refused(Entity hero, Txt reason) {
                hero.getComponent(ClientConnectionComponent.class).ifPresent(c -> {
                    var denied = new Protocol.Denied();
                    denied.reason = reason;
                    Match.this.outbox.toOne(c.connectionId(), denied);
                });
            }
        });
        var hits = new HitResolver(rng, this.record);
        world = new World()
            .addSystem(new MovementStatsSystem())
            .addSystem(new CooldownSystem())
            .addSystem(new PlayerInputSystem(level, this.record::abilityUsed))
            .addSystem(new ArtefactSystem(hits))
            .addSystem(new LeashSystem())
            .addSystem(new AggroSystem())
            .addSystem(new RoamSystem(nav, rng))
            .addSystem(new ChaseSystem(nav))
            .addSystem(new StrikeSystem(rng, hits))
            .addSystem(new DashSystem(level, hits))
            .addSystem(new HopSystem(level))
            .addSystem(new PhysicsSystem(level))
            .addSystem(pickups)
            .addSystem(new CoinPickupSystem(level, this::coinsTaken))
            .addSystem(new ProjectileSystem(rng, level, hits))
            .addSystem(new HitReactionSystem(level))
            .addSystem(new FacingSystem())
            .addSystem(new ManaSystem())
            .addSystem(new EffectSystem())
            .addSystem(new AttackInputSystem(rng, hits))
            .addSystem(new ShootInputSystem(level))
            .addSystem(new ArrowRainSystem(rng))
            .addSystem(new TotemSystem(hits))
            .addSystem(new AreaFlashSystem())
            .addSystem(new AnimationSystem())
            .addSystem(new DeathSystem(this::died))
            .addSystem(new MobClearSystem(recorder::killed))
            .addSystem(new MobLootSystem(rng, ids))
            .addSystem(new XpRewardSystem(rng, new XpRewardSystem.Listener() {
                @Override
                public void gainXp(int connection, int amount, Vector3 at) {
                    rewardXp(connection, amount, at);
                }

                @Override
                public void kill(int connection) {
                    Match.this.record.kill(connection);
                }
            }))
            .addSystem(chests)
            .addSystem(holds)
            .addSystem(snapshots);

        // Every spawner puts things at floor height: each is lifted onto its tile, which may be raised.
        var kept = recorder.contents();
        if (kept.isPresent()) spawnKept(kept.get());
        else {
            for (var at : level.markers(MarkerKind.MOB)) if (!recorder.gone(at)) spawnMob(at);
            for (var at : level.markers(MarkerKind.ITEM)) if (!recorder.gone(at))
                placed(at, Item.spawn(world, ItemInstance.plain(WarriorWeapons.DULL_SWORD), at.f(), at.g()));
        }
        for (var at : level.markers(MarkerKind.CHEST))
            placed(at, Chest.spawn(world, LootTables.CHEST, at.f(), at.g()));
        place.doors().forEach((at, exit) -> grounded(Door.spawn(world, exit.to(), exit.way().look,
            exit.way().opens, at.f(), at.g(), Door.facing(at.turn()))));
    }

    /**
     * The mob {@code at} rolls, on its marker.
     */
    private Entity spawnMob(Marker at) {
        var mob = EnemySpawner.spawn(world, level.pool(at.ref()).roll(recorder.mobRoll(at)), at.f(), at.g());
        placed(at, mob);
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
        for (var loot : kept.loot()) {
            var at = loot.at();
            Marker marker = null;
            if (loot.marker() != null) {
                marker = items.get(loot.marker());
                if (marker == null) continue;
            }
            var e = loot.item() == null ? Coin.spawn(world, loot.coins(), at.x, at.y, at.z)
                : Item.spawn(world, loot.item(), at.x, at.y, at.z);
            if (loot.owner() != null) Item.owned(e, loot.owner(), ids);
            if (marker != null) recorder.mark(marker, e);
        }
    }

    /**
     * Keeps what lives and lies in this match now in its room's {@link LevelState}, so a match built from it after a
     * reload finds the room as it is ({@link RoomContents}). Between ticks only.
     */
    void capture() {
        recorder.keep(world);
    }

    /**
     * {@link #grounded Grounds} {@code e} and has the recorder mark it with {@code marker}, which it came from.
     */
    private void placed(Marker marker, Entity e) {
        recorder.mark(marker, grounded(e));
    }

    /**
     * Puts {@code e} on the top of the tile it stands on, rather than at {@link Level#FLOOR_H} where spawners put it.
     */
    private Entity grounded(Entity e) {
        e.getComponent(TransformComponent.class).ifPresent(t -> {
            t.pos.z = level.top(Math.round(t.pos.x), Math.round(t.pos.y));
            e.getComponent(RoamComponent.class).ifPresent(roam -> roam.home.z = t.pos.z);
        });
        return e;
    }

    /**
     * Brings {@code player}, playing on {@code connection}, into this match other than through a door, as at the
     * game's start or coming back to it: its hero appears at the level's {@link Level#spawns}. See
     * {@link #enter(int, Player, Array)}.
     */
    void enter(int connection, Player player) {
        enter(connection, player, level.spawns());
    }

    /**
     * Brings {@code player}, playing on {@code connection}, into this match through a door from room {@code from}
     * (null for the level the game starts on): its hero appears on a door, as {@link Place#arrivals} says. See
     * {@link #enter(int, Player, Array)}.
     */
    void arrive(int connection, Player player, RoomId from) {
        enter(connection, player, place.arrivals(from));
    }

    /**
     * As {@link #arrive}, but a dead player gets its hero back on the door, with {@link Tombstone#RESPAWN_HEALTH} of
     * its max health: the party came into a new spine room through a main exit. Its grave is gone with its old room.
     */
    void arriveRevived(int connection, Player player, RoomId from) {
        boolean dead = player.dead();
        if (dead) {
            player.grave = null;
            // A hero back from death starts afresh: no cooldowns or effects from before.
            player.vitals = null;
        }
        arrive(connection, player, from);
        if (!dead) return;
        player.hero.getComponent(HealthComponent.class).ifPresent(h -> h.set(h.max() * Tombstone.RESPAWN_HEALTH));
        lifeChanged = true;
        Log.info("Server", player.name + " respawned");
    }

    /**
     * Sends the client of {@code connection} the level, then gives {@code player} a hero at the next of {@code at},
     * unless its hero is dead: then it only gets its sheet, and watches the others. The level comes first, so the
     * client has its world before the first snapshot.
     */
    private void enter(int connection, Player player, Array<Vector2> at) {
        players.put(connection, player);
        // A player who comes back has a new connection, but the chests it opened stay gone for it.
        recorder.reopen(world, connection, player.uid);
        var data = new Protocol.LevelData();
        data.json = LevelFormat.writeCompact(level);
        outbox.toOne(connection, data);
        if (player.dead()) send(connection, player, EnumSet.allOf(HeroSheet.Part.class));
        else spawnHero(connection, player, at);
    }

    /**
     * Whether the player of {@code connection} is in this match.
     */
    boolean has(int connection) {
        return players.containsKey(connection);
    }

    /**
     * The connection of every player in this match.
     */
    int[] connections() {
        return outbox.connections();
    }

    boolean isEmpty() {
        return players.size == 0;
    }

    boolean lobby() {
        return lobby;
    }

    /**
     * Whether a hero lives here: a body in the world, or, in the lobby, any player whose hero is not dead for good, as
     * it comes back.
     */
    boolean hasLife() {
        for (var player : players.values()) if (lobby ? !player.dead() : body(player).isPresent()) return true;
        return false;
    }

    /**
     * The match's world; for tests.
     */
    World world() {
        return world;
    }

    /**
     * Who plays on each connection of this match, for loot owned by a player; for tests.
     */
    PlayerIds ids() {
        return ids;
    }

    /**
     * The room of the run this match plays, null for the level the game starts on.
     */
    RoomId room() {
        return place.room();
    }

    /**
     * Makes every door wait for the players named {@code names}, or open when it is empty.
     */
    void await(List<String> names) {
        var copy = List.copyOf(names);
        world.each(DoorComponent.class, door -> door.waiting = copy);
    }

    /**
     * The players who opened a door since the last call, each with the room it leads to, in order; forgets
     * them.
     */
    List<Crossing> takeCrossings() {
        var taken = List.copyOf(crossings);
        crossings.clear();
        return taken;
    }

    /**
     * Takes the player of {@code connection} out of this match, as it leaves the game or the level: its hero's body
     * goes, with everything it brought ({@link Belongings}), and its next one starts with its health and mana. Returns the player, if it was here.
     * Between ticks only: the body is gone at once, as a match the party left is not ticked again until it comes back.
     */
    Optional<Player> leave(int connection) {
        var player = Optional.ofNullable(players.remove(connection));
        player.ifPresent(this::removeHero);
        world.removeDespawned();
        return player;
    }

    /**
     * Takes the player's hero out of the world, with everything it brought ({@link Belongings}).
     */
    private void removeHero(Player player) {
        if (player.hero == null) return;
        var hero = player.hero;
        Belongings.despawn(world, hero);
        world.despawn(hero);
        player.vitals = player.vitalsNow();
        player.hero = null;
    }

    /**
     * Handles a client message about play; false if it is not one.
     */
    boolean handle(int connection, Object message) {
        return handlers.handle(connection, message);
    }

    /**
     * One server step: outside the lobby, each dead player's grave stands in its room first, so this tick's snapshot
     * shows it; then every system; then, in the lobby, a new hero for each player whose hero died, and anywhere else
     * the heroes revived at their graves come back.
     */
    void tick(float delta) {
        if (!lobby) placeGraves();
        world.update(delta);
        if (lobby) respawnDead();
        else reviveHeld();
    }

    /**
     * Brings back the hero of each grave held long enough this tick ({@link HoldSystem}), at its grave, with
     * {@link Tombstone#HEALTH} of its max health: its player has no grave any more, and the grave goes.
     */
    private void reviveHeld() {
        for (var tombstone : revives) {
            for (var entry : players) {
                var player = entry.value;
                if (tombstones.get(player) != tombstone) continue;
                var grave = player.grave;
                player.grave = null;
                tombstones.remove(player);
                world.despawn(tombstone);
                // A hero back from death starts afresh: no cooldowns or effects from before.
                player.vitals = null;
                spawnHero(entry.key, player, Array.with(new Vector2(grave.f(), grave.g())));
                player.hero.getComponent(HealthComponent.class).ifPresent(h -> h.set(h.max() * Tombstone.HEALTH));
                lifeChanged = true;
                Log.info("Server", player.name + " was revived");
                break;
            }
        }
        revives.clear();
    }

    /**
     * Keeps a grave standing for each player in the match whose hero died in this room and whose body is gone, and
     * none for anyone else: a player who left, or one brought back.
     */
    private void placeGraves() {
        var it = tombstones.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            if (players.containsValue(entry.getKey(), true) && diedHere(entry.getKey())) continue;
            world.despawn(entry.getValue());
            it.remove();
        }
        for (var player : players.values()) {
            if (!diedHere(player) || tombstones.containsKey(player) || body(player).isPresent()) continue;
            var grave = player.grave;
            tombstones.put(player, grounded(Tombstone.spawn(world, player.name, grave.f(), grave.g())));
        }
    }

    /**
     * Whether the player's hero is dead and fell in this room.
     */
    private boolean diedHere(Player player) {
        return player.dead() && Objects.equals(player.grave.room(), place.room());
    }

    /**
     * Gives the player a new hero at the next of {@code spawns}, as hurt as its last one left its level, and welcomes the client to it. The client then treats
     * the hero with that id as its own; a replica of an older hero of theirs is gone from snapshots by then.
     */
    private void spawnHero(int connection, Player player, Array<Vector2> spawns) {
        var at = spawns.get(joined++ % spawns.size);
        var hero = grounded(player.sheet.spawn(world, at.x, at.y));
        hero.addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(connection));
        if (player.vitals != null) player.vitals.applyTo(hero);
        // The body knows better from now on (Player.vitalsNow).
        player.vitals = null;
        if (lobby) hero.addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        player.hero = hero;
        var welcome = new Protocol.Welcome();
        welcome.heroId = snapshots.assignId(hero);
        outbox.toOne(connection, welcome);
        send(connection, player, EnumSet.allOf(HeroSheet.Part.class));
    }

    /**
     * Gives the player of {@code connection} {@code amount} XP, as {@link HeroSheet#gainXp} does, dead or alive. Does
     * nothing for a player who left.
     */
    void gainXp(int connection, int amount) {
        player(connection).ifPresent(player -> {
            int before = player.sheet.progress().level();
            update(connection, player, player.sheet.gainXp(amount));
            int now = player.sheet.progress().level();
            if (now == before) return;
            record.level(connection, now);
            Log.info("Server", player.name + " reached level " + now);
        });
    }

    /**
     * Gives the player of {@code connection} {@code amount} XP for its share of a mob that died at {@code at}, and tells
     * its client where it came from, so the client shows XP dust flying from there. Does nothing for a player who left.
     */
    private void rewardXp(int connection, int amount, Vector3 at) {
        if (!players.containsKey(connection)) return;
        var gained = new Protocol.XpGained();
        gained.tick = snapshots.tick();
        gained.f = at.x;
        gained.g = at.y;
        gained.h = at.z;
        gained.amount = amount;
        outbox.toOne(connection, gained);
        record.xp(connection, amount);
        gainXp(connection, amount);
    }

    /**
     * Sends the client of {@code connection} the state of each changed part of its player's {@link HeroSheet}.
     */
    private void send(int connection, Player player, Set<HeroSheet.Part> changed) {
        for (var message : SheetMessages.of(player.sheet, changed)) outbox.toOne(connection, message);
    }

    /**
     * Brings the player's body, if it has one, in line with the {@code changed} parts of its sheet, then sends them.
     */
    private void update(int connection, Player player, Set<HeroSheet.Part> changed) {
        body(player).ifPresent(body -> player.sheet.refresh(body, changed));
        send(connection, player, changed);
    }

    /**
     * Tells the client whose hero took {@code drop}, so it can show the item flying to the
     * hero, and sends its new inventory. Other clients just see the item gone from the next snapshot.
     */
    private void pickedUp(int connection, Entity drop) {
        recorder.taken(drop);
        var message = new Protocol.PickedUp();
        message.id = drop.getComponent(NetIdComponent.class).orElseThrow().id();
        outbox.toOne(connection, message);
        player(connection).ifPresent(player -> send(connection, player, EnumSet.of(HeroSheet.Part.INVENTORY)));
    }

    /**
     * Gives the player of {@code connection} the {@code amount} coins its hero took from the pile with network id
     * {@code pileId}, and tells its client, so it shows them flying to its coin counter. Does nothing for a player
     * who left.
     */
    private void coinsTaken(int connection, int pileId, int amount) {
        player(connection).ifPresent(player -> {
            var gained = new Protocol.CoinsGained();
            gained.id = pileId;
            gained.amount = amount;
            outbox.toOne(connection, gained);
            record.coins(connection, amount);
            send(connection, player, player.sheet.addCoins(amount));
        });
    }

    /**
     * Sells the item in bag cell {@code cell} of the player's living hero, as {@link HeroSheet#sell} does; otherwise
     * does nothing.
     */
    private void sell(int connection, int cell) {
        livingPlayer(connection).ifPresent(player -> {
            var item = player.sheet.inventory().get(cell);
            var changed = player.sheet.sell(cell);
            if (!changed.isEmpty()) item.ifPresent(sold ->
                Log.info("Server", player.name + " sold " + sold.def().id() + " for " + sold.def().value()));
            send(connection, player, changed);
        });
    }

    /**
     * Throws the item in bag cell {@code cell} of the player's living hero on the ground in front of it, where it aims,
     * as a public item; does nothing for an empty cell, an equip slot or a dying hero.
     */
    private void drop(int connection, int cell) {
        livingPlayer(connection)
            .filter(player -> !player.hero.hasComponent(DyingComponent.class))
            .ifPresent(player -> player.sheet.drop(cell).ifPresent(item -> {
                var from = player.hero.getComponent(TransformComponent.class).orElseThrow().pos;
                var aim = player.hero.getComponent(AimComponent.class).orElseThrow().dir;
                Item.toss(world, item, from, aim.x * DROP_DISTANCE, aim.y * DROP_DISTANCE);
                send(connection, player, EnumSet.of(HeroSheet.Part.INVENTORY));
                Log.info("Server", player.name + " dropped " + item.def().id());
            }));
    }

    /**
     * Records the death of the hero of {@code connection}, as it starts dying; outside the lobby its player gets a
     * {@link Grave} where it fell.
     */
    private void died(int connection) {
        record.death(connection);
        if (lobby) return;
        lifeChanged = true;
        player(connection).ifPresent(player -> hero(player)
            .flatMap(hero -> hero.getComponent(TransformComponent.class))
            .ifPresent(t -> player.grave = new Grave(place.room(), t.pos.x, t.pos.y, t.pos.z)));
    }

    /**
     * Whether the game must be saved now, as a hero died for good or came back, or a chest was opened since the last
     * call: closing the game must not undo a death or a revive, nor let a chest be opened twice. Forgets it.
     */
    boolean takeSaveDue() {
        boolean taken = lifeChanged | recorder.takeChanged();
        lifeChanged = false;
        return taken;
    }

    /**
     * Random numbers for {@code chest}'s loot for the player of {@code connection} ({@link LevelRecorder#chestRolls}).
     */
    private SplittableRandom chestRolls(Entity chest, int connection) {
        return player(connection).map(player -> recorder.chestRolls(chest, player.uid)).orElse(rng);
    }

    /**
     * Respawns each hero that died and was despawned by {@link DeathSystem}, unless it died outside the lobby. Lobby
     * only.
     */
    private void respawnDead() {
        for (var entry : players) {
            if (entry.value.dead() || world.contains(entry.value.hero)) continue;
            spawnHero(entry.key, entry.value, level.spawns());
            Log.info("Server", entry.value.name + " respawned");
        }
    }

    private void input(int connection, Protocol.Input input) {
        livingPlayer(connection).flatMap(player -> player.hero.getComponent(PlayerInputComponent.class))
            .ifPresent(in -> in.add(input));
    }

    /**
     * Spends the player's points on a skill of its hero, if its requirements and cost allow; otherwise does nothing.
     */
    private void unlockSkill(int connection, String id) {
        livingPlayer(connection).ifPresent(player -> {
            var changed = player.sheet.unlockSkill(id, player.hero);
            if (!changed.isEmpty()) Log.info("Server", player.name + " unlocked " + id);
            send(connection, player, changed);
        });
    }

    /**
     * Swaps two inventory cells of the player's living hero, if the items fit where they go; otherwise does nothing.
     */
    private void moveItem(int connection, int from, int to) {
        livingPlayer(connection).ifPresent(player -> update(connection, player, player.sheet.moveItem(from, to)));
    }

    /**
     * Applies {@code enchant} to the item in inventory cell {@code cell} of the player of {@code connection}, as
     * {@link HeroSheet#enchant} does, and tells its client. On a worn item the hero's stats and perks change at once. The one way enchanting happens during play, whatever
     * offers it. Returns false and changes nothing if the cell is empty or its item cannot take {@code enchant}.
     */
    boolean enchant(int connection, int cell, Enchant enchant) {
        var found = player(connection);
        if (found.isEmpty()) return false;
        var player = found.get();
        var changed = player.sheet.enchant(cell, enchant);
        if (changed.isEmpty()) return false;
        update(connection, player, changed);
        Log.info("Server", player.name + " enchanted cell " + cell + " with " + enchant.def().id() + " "
            + enchant.level());
        return true;
    }

    /**
     * Queues the player's click on a thing in the world for {@link PickupSystem} and {@link ChestSystem}: each acts
     * only on its own kind of thing, and checks reach. Doors and graves work by holding instead ({@link Protocol.Input#held}).
     */
    private void interact(int connection, int id) {
        livingPlayer(connection).ifPresent(player -> {
            pickups.request(player.hero, id);
            chests.request(player.hero, id);
        });
    }

    /**
     * The player of {@code connection}, if it is in this match.
     */
    private Optional<Player> player(int connection) {
        return Optional.ofNullable(players.get(connection));
    }

    /**
     * The player of {@code connection} if its hero is in the world: after a death, until a respawn, there is no hero
     * to change.
     */
    private Optional<Player> livingPlayer(int connection) {
        return player(connection).filter(player -> body(player).isPresent());
    }

    /**
     * The player's hero, alive or dying, if it has one in this match.
     */
    private static Optional<Entity> hero(Player player) {
        return Optional.ofNullable(player.hero);
    }

    /**
     * The player's hero if it is in the world; empty after a death, until a respawn.
     */
    private Optional<Entity> body(Player player) {
        return hero(player).filter(world::contains);
    }

    /**
     * The player of {@code connection} opened a door to room {@code to}.
     */
    record Crossing(int connection, RoomId to) {
    }
}
