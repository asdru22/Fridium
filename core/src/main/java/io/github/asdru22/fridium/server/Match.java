package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.content.items.WarriorWeapons;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.entities.Chest;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.Protocol;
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
import io.github.asdru22.fridium.systems.inventory.DoorSystem;
import io.github.asdru22.fridium.systems.inventory.CoinPickupSystem;
import io.github.asdru22.fridium.systems.inventory.MobLootSystem;
import io.github.asdru22.fridium.systems.progression.XpRewardSystem;
import io.github.asdru22.fridium.systems.inventory.PickupSystem;
import io.github.asdru22.fridium.systems.net.SnapshotSystem;
import io.github.asdru22.fridium.systems.physics.FacingSystem;
import io.github.asdru22.fridium.systems.physics.HopSystem;
import io.github.asdru22.fridium.systems.physics.MovementStatsSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * One level being played: its {@link World}, with every server system, and the heroes of the players in it. Mobs,
 * items and chests appear at the level's markers when it is made; each player's hero once it {@link #enter enters}.
 * Moving everyone to another level means a new match for the same players, who keep their {@link HeroSheet}s.
 * <p>
 * In the lobby a dead hero comes back, and nothing counts for the game's {@link GameRecord}. Anywhere else a dead hero
 * stays dead, its player keeping its sheet with no body, and once no player has a hero left the game is over: every
 * client gets the {@link Protocol.GameSummary} and the match stops. Tick thread only.
 */
final class Match {
    private final Outbox outbox;
    private final Level level;
    /**
     * Id of the map {@link #level} was loaded from, for graves.
     */
    private final String map;
    /**
     * Every player in the match by connection id, shared with the {@link GameServer}, which adds and removes them.
     */
    private final IntMap<Player> players;
    /**
     * What each client message about play does, by connection id.
     */
    private final MessageHandlers<Integer> handlers = new MessageHandlers<Integer>()
        .on(Protocol.Input.class, this::input)
        .on(Protocol.UnlockSkill.class, (id, m) -> unlockSkill(id, m.id))
        .on(Protocol.MoveItem.class, (id, m) -> moveItem(id, m.from, m.to))
        .on(Protocol.Interact.class, (id, m) -> interact(id, m.id))
        .on(Protocol.SellItem.class, (id, m) -> sell(id, m.cell));
    private final World world;
    private final SnapshotSystem snapshots;
    private final PickupSystem pickups;
    private final ChestSystem chests;
    private final DoorSystem doors;
    /**
     * Id of the map an opened door leads to, until the {@link GameServer} moves the party there; null before.
     */
    private String crossing;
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
     * Where heroes entering this match appear: {@link Level#arrivals} for the map the party came from.
     */
    private Array<Vector2> arrivals;
    /**
     * Whether the game ended here: nothing more is ticked.
     */
    private boolean over;

    /**
     * A match on {@code level}, loaded from the map with id {@code map}, for {@code players}, reporting to
     * {@code record} unless it is the {@code lobby}.
     */
    Match(String map, Level level, Outbox outbox, IntMap<Player> players, SplittableRandom rng, GameRecord record,
          boolean lobby) {
        this.map = map;
        this.level = level;
        this.outbox = outbox;
        this.players = players;
        this.lobby = lobby;
        this.record = lobby ? new GameRecord() : record;
        arrivals = level.heroSpawns();
        var nav = NavGrid.of(level);
        snapshots = new SnapshotSystem(outbox);
        pickups = new PickupSystem(this::pickedUp);
        chests = new ChestSystem(rng);
        doors = new DoorSystem(to -> crossing = to);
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
            .addSystem(new AnimationSystem())
            .addSystem(new DeathSystem(this::died))
            .addSystem(new MobLootSystem(rng))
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
            .addSystem(doors)
            .addSystem(snapshots);

        for (var at : level.markers(MarkerKind.MOB))
            EnemySpawner.spawn(world, level.pool(at.ref()).roll(rng), at.f(), at.g());
        for (var at : level.markers(MarkerKind.ITEM)) Item.spawn(world, ItemInstance.plain(WarriorWeapons.DULL_SWORD), at.f(), at.g());
        for (var at : level.markers(MarkerKind.CHEST)) Chest.spawn(world, LootTables.CHEST, at.f(), at.g());
        for (var at : level.markers(MarkerKind.DOOR))
            Door.spawn(world, at.ref(), at.f(), at.g(), Door.facing(at.turn()));
    }

    /**
     * Sends the client of {@code connection}, which must be in {@link #players}, the level, then gives it a hero in
     * it, unless its hero is dead: then it only gets its sheet, and watches the others. The level comes first, so the
     * client has its world before the first snapshot.
     */
    void enter(int connection) {
        var data = new Protocol.LevelData();
        data.json = LevelFormat.writeCompact(level);
        outbox.toOne(connection, data);
        var player = players.get(connection);
        if (player.dead()) send(connection, player, EnumSet.allOf(HeroSheet.Part.class));
        else spawnHero(connection, player, arrivals);
    }

    /**
     * Id of the map this match plays.
     */
    String map() {
        return map;
    }

    /**
     * The party came through a door from the map with id {@code from}: heroes entering from now on appear on the doors
     * leading back there, if there are any.
     */
    void arriveFrom(String from) {
        arrivals = level.arrivals(from);
    }

    /**
     * Makes every door wait for the players named {@code names}, or open when it is empty.
     */
    void await(List<String> names) {
        DoorSystem.await(world, names);
    }

    /**
     * Id of the map a door was opened to, or null if none was: the {@link GameServer} moves the party there.
     */
    String crossing() {
        return crossing;
    }

    /**
     * Forgets the door last opened, whose level could not be reached, so the party stays and may open it again.
     */
    void stayAfterCrossing() {
        crossing = null;
    }

    /**
     * Removes the hero of {@code player}, who left the game.
     */
    void leave(Player player) {
        if (player.hero != null) world.despawn(player.hero);
    }

    /**
     * Handles a client message about play; false if it is not one.
     */
    boolean handle(int connection, Object message) {
        return handlers.handle(connection, message);
    }

    /**
     * One server step: every system, then, in the lobby, a new hero for each player whose hero died; elsewhere, the
     * end of the game once no player has a hero. Nothing once the game is over.
     */
    void tick(float delta) {
        if (over) return;
        world.update(delta);
        // The lobby's record is thrown away, so the game's length runs only once the players left the lobby.
        record.tick(delta);
        if (lobby) respawnDead();
        else endIfAllDead();
    }

    /**
     * Whether the game ended in this match.
     */
    boolean over() {
        return over;
    }

    /**
     * Ends the game once every player's hero is gone: dead and despawned, or left with its player. A match nobody is in
     * any more has nobody to tell.
     */
    private void endIfAllDead() {
        if (players.size == 0) return;
        for (var player : players.values()) if (body(player) != null) return;
        over = true;
        outbox.toAll(record.summary());
        Log.info("Server", "Game over");
    }

    /**
     * Gives the player a new hero at the next of {@code spawns} and welcomes the client to it. The client then treats
     * the hero with that id as its own; a replica of an older hero of theirs is gone from snapshots by then.
     */
    private void spawnHero(int connection, Player player, Array<Vector2> spawns) {
        var at = spawns.get(joined++ % spawns.size);
        var hero = player.sheet.spawn(world, at.x, at.y);
        hero.addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(connection));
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
        var player = players.get(connection);
        if (player == null) return;
        int before = player.sheet.progress().level();
        send(connection, player, player.sheet.gainXp(amount, body(player)));
        int now = player.sheet.progress().level();
        if (now == before) return;
        record.level(connection, now);
        Log.info("Server", player.name + " reached level " + now);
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
     * Tells the client whose hero took the item with network id {@code itemId}, so it can show the item flying to the
     * hero, and sends its new inventory. Other clients just see the item gone from the next snapshot.
     */
    private void pickedUp(int connection, int itemId) {
        var message = new Protocol.PickedUp();
        message.id = itemId;
        outbox.toOne(connection, message);
        var player = players.get(connection);
        if (player != null) send(connection, player, EnumSet.of(HeroSheet.Part.INVENTORY));
    }

    /**
     * Gives the player of {@code connection} the {@code amount} coins its hero took from the pile with network id
     * {@code pileId}, and tells its client, so it shows them flying to its coin counter. Does nothing for a player
     * who left.
     */
    private void coinsTaken(int connection, int pileId, int amount) {
        var player = players.get(connection);
        if (player == null) return;
        var gained = new Protocol.CoinsGained();
        gained.id = pileId;
        gained.amount = amount;
        outbox.toOne(connection, gained);
        record.coins(connection, amount);
        send(connection, player, player.sheet.addCoins(amount));
    }

    /**
     * Sells the item in bag cell {@code cell} of the player's living hero, as {@link HeroSheet#sell} does; otherwise
     * does nothing.
     */
    private void sell(int connection, int cell) {
        var player = livingPlayer(connection);
        if (player == null) return;
        var item = player.sheet.inventory().get(cell);
        var changed = player.sheet.sell(cell);
        if (!changed.isEmpty())
            Log.info("Server", player.name + " sold " + item.def().id() + " for " + item.def().value());
        send(connection, player, changed);
    }

    /**
     * Records the death of the hero of {@code connection}, as it starts dying; outside the lobby its player gets a
     * {@link Grave} where it fell.
     */
    private void died(int connection) {
        record.death(connection);
        var player = players.get(connection);
        if (lobby || player == null || player.hero == null) return;
        player.hero.getComponent(TransformComponent.class)
            .ifPresent(t -> player.grave = new Grave(map, t.pos.x, t.pos.y, t.pos.z));
    }

    /**
     * Respawns each hero that died and was despawned by {@link DeathSystem}, unless it died outside the lobby. Lobby
     * only.
     */
    private void respawnDead() {
        for (var entry : players) {
            if (entry.value.dead() || world.contains(entry.value.hero)) continue;
            spawnHero(entry.key, entry.value, level.heroSpawns());
            Log.info("Server", entry.value.name + " respawned");
        }
    }

    private void input(int connection, Protocol.Input input) {
        var player = livingPlayer(connection);
        if (player != null) player.hero.getComponent(PlayerInputComponent.class).ifPresent(in -> in.add(input));
    }

    /**
     * Spends the player's points on a skill of its hero, if its requirements and cost allow; otherwise does nothing.
     */
    private void unlockSkill(int connection, String id) {
        var player = livingPlayer(connection);
        if (player == null) return;
        var changed = player.sheet.unlockSkill(id, player.hero);
        if (!changed.isEmpty()) Log.info("Server", player.name + " unlocked " + id);
        send(connection, player, changed);
    }

    /**
     * Swaps two inventory cells of the player's living hero, if the items fit where they go; otherwise does nothing.
     */
    private void moveItem(int connection, int from, int to) {
        var player = livingPlayer(connection);
        if (player == null) return;
        send(connection, player, player.sheet.moveItem(from, to, player.hero));
    }

    /**
     * Applies {@code enchant} to the item in inventory cell {@code cell} of the player of {@code connection}, as
     * {@link HeroSheet#enchant} does, and tells its client. On a worn item the hero's stats and perks change at once. The one way enchanting happens during play, whatever
     * offers it. Returns false and changes nothing if the cell is empty or its item cannot take {@code enchant}.
     */
    boolean enchant(int connection, int cell, Enchant enchant) {
        var player = players.get(connection);
        if (player == null) return false;
        var changed = player.sheet.enchant(cell, enchant, body(player));
        if (changed.isEmpty()) return false;
        send(connection, player, changed);
        Log.info("Server", player.name + " enchanted cell " + cell + " with " + enchant.def().id() + " "
            + enchant.level());
        return true;
    }

    /**
     * Queues the player's click on a thing in the world for {@link PickupSystem}, {@link ChestSystem} and
     * {@link DoorSystem}: each acts only on its own kind of thing, and checks reach.
     */
    private void interact(int connection, int id) {
        var player = livingPlayer(connection);
        if (player == null) return;
        pickups.request(player.hero, id);
        chests.request(player.hero, id);
        doors.request(player.hero, id);
    }

    /**
     * The player of {@code connection} if its hero is in the world, or null: after a death, until a respawn, there is
     * no hero to change.
     */
    private Player livingPlayer(int connection) {
        var player = players.get(connection);
        return player != null && body(player) != null ? player : null;
    }

    /**
     * The player's hero if it is in the world, or null after a death, until a respawn.
     */
    private Entity body(Player player) {
        return player.hero != null && world.contains(player.hero) ? player.hero : null;
    }
}
