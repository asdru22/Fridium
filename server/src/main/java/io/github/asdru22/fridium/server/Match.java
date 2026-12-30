package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.combat.Belongings;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.level.CampfireComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.level.TombstoneComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.npcs.NpcWindow;
import io.github.asdru22.fridium.content.progression.MobGrowth;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Tombstone;
import io.github.asdru22.fridium.level.BlockEvents;
import io.github.asdru22.fridium.level.LevelChanger;
import io.github.asdru22.fridium.level.StruckTiles;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.server.route.DoorLocks;
import io.github.asdru22.fridium.systems.combat.DeathSystem;
import io.github.asdru22.fridium.systems.inventory.BlockLootSystem;
import io.github.asdru22.fridium.systems.net.SnapshotSystem;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

/**
 * One level being played: its {@link World}, with every server system ({@link MatchSystems}), and the players in it
 * with their heroes. Mobs, items and chests appear at the level's markers when it is made, or, in a room
 * {@link #capture kept} before, what lived and lay there then ({@link RoomContents}); each player's hero once it
 * {@link #enter enters}. What clients ask of it is for {@link HeroRequests}, {@link SheetRequests},
 * {@link CommandRequests} and each {@link NpcService} to do.
 * <p>
 * Players join and leave one at a time; a door ({@link #takeCrossings}) takes them all to the next match, keeping
 * their {@link HeroSheet}s, as {@link Matches} keeps the party in one match. A match the party left stays as it is,
 * not ticked, until the party comes back ({@link Matches}): nothing of the party stays behind in it, and entering it
 * again spawns nothing from its markers. Messages "to everyone" reach only this match's players
 * ({@link MatchOutbox}).
 * <p>
 * What differs from level to level is its {@link LevelRules}: in the lobby a dead hero comes back and nothing counts
 * for the game's {@link GameRecord}; once the run began, time also stands still there for heroes
 * ({@link TimeStoppedComponent}). Anywhere else a dead hero
 * stays dead, its player keeping its sheet with no body and watching the others, until it is revived ({@link Graves});
 * whether the game is over is for {@link Matches} to say. Tick thread only.
 */
final class Match {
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
     * The same players, for what deals with one of them.
     */
    private final Roster roster;
    /**
     * Whose loot is whose: the id of the player on each connection, so loot stays its player's on a new connection.
     */
    private final PlayerIds ids;
    /**
     * What each client message about play does, by connection id.
     */
    private final MessageHandlers<Integer> handlers = new MessageHandlers<>();
    private final World world;
    private final SnapshotSystem snapshots;
    /**
     * Changes {@link #level} for the systems that may.
     */
    private final LevelChanger changer;
    private final HitResolver hits;
    /**
     * The NPCs' windows and who has one open.
     */
    private final NpcServices npcs;
    /**
     * Players who opened a door this tick, until {@link Matches} moves them.
     */
    private final List<Crossing> crossings = new ArrayList<>();
    /**
     * The dead of this level and their graves.
     */
    private final Graves graves;
    private final Campfires campfires;
    /**
     * Where the game's statistics go; a throwaway one on a level that counts for none.
     */
    private final GameRecord record;
    private int joined;

    /**
     * A match at {@code place}, as {@code state} left it, its fights made for {@code size}, sending through
     * {@code outbox} to its players only, reporting to {@code record} unless the level's {@link LevelRules} say it counts for nothing. A door opens only with every living hero near it
     * ({@link io.github.asdru22.fridium.entities.DoorRule}).
     */
    Match(Place place, LevelState state, PartySize size, Outbox outbox, SplittableRandom rng, GameRecord record) {
        this.place = place.onOwnLevel();
        this.level = this.place.level();
        this.rng = rng;
        recorder = new LevelRecorder(state, rng);
        recorder.applyChanges(level);
        this.outbox = new MatchOutbox(outbox, players);
        this.record = place.rules().recorded() ? record : new GameRecord();
        world = new World();
        roster = new Roster(players, world, this.outbox);
        ids = roster::uid;
        var nav = NavGrid.of(level);
        snapshots = new SnapshotSystem(this.outbox);
        var struck = new StruckTiles(level);
        changer = new LevelChanger(level, nav, change -> {
            struck.changed(change.f(), change.g());
            recorder.changed(change);
            this.outbox.toAll(change.toMessage(snapshots.tick()));
        });
        var blockLoot = new BlockLootSystem(rng, this.outbox::connections, ids);
        var blocks = new BlockEvents(level, changer, struck, snapshots::tick, blockLoot);
        hits = new HitResolver(rng, this.record, blocks);
        campfires = new Campfires(hits.healing(), recorder, ids);
        npcs = new NpcServices(this.outbox, services(), handlers);
        var systems = new MatchSystems(world, this.place, nav, rng, hits, blocks, blockLoot, recorder, roster,
            this.outbox, snapshots, npcs, new Reports());
        // The level the game starts on is no room of the run, so it has no depth.
        var growth = place.room() == null ? MobGrowth.NONE : MobGrowth.atDepth(place.room().depth());
        var commands = new Commands(world, level, size, growth, place.loot(), rng, npc -> npcs.came(npc, roster.all()));
        graves = new Graves(world, level, place.room(), players, this::spawnHero);
        new HeroRequests(roster, systems.pickups, systems.chests, systems.visits).listen(handlers);
        new SheetRequests(world, roster, this.outbox, place.rules().keepsDrops()).listen(handlers);
        new CommandRequests(commands, roster, npcs, this.record, this.outbox).listen(handlers);

        var spawner = new MarkerSpawner(world, level, recorder, ids, size, growth, place.loot());
        spawner.spawn(place.doors());
        // What an NPC sells or did is kept in the room's state, which a level that counts for nothing does not save.
        if (place.rules().recorded()) spawner.spawnNpcs();
        // The level the game starts on is no room of the run, and is never locked.
        if (place.room() != null) DoorLocks.apply(world, level, place.doors());
    }

    /**
     * What each kind of NPC does. A merchant sells items as this level's {@link Place#loot} has them.
     */
    private Map<NpcWindow, NpcService> services() {
        return Map.of(
            NpcWindow.TRADE, new TradeService(world, outbox, recorder, place.loot(), roster),
            NpcWindow.ENCHANT, new EnchantService(outbox, recorder, roster),
            NpcWindow.RAISE, new SmithService(outbox, recorder, roster, place.depth()),
            NpcWindow.RESET, new DruidService(world, recorder, roster));
    }

    /**
     * Keeps what lives and lies in this match now in its room's {@link LevelState}, so a match built from it after a
     * reload finds the room as it is ({@link RoomContents}). Between ticks only.
     */
    void capture() {
        recorder.keep(world);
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
     * Sends the client of {@code connection} the level, then gives {@code player} a hero at the next of {@code at},
     * unless its hero is dead: then it only gets its sheet, and watches the others. A player whose grave went with its
     * depth ({@link Player#respawning}) comes back there instead ({@link Graves#revive}). The level comes first, so the
     * client has its world before the first snapshot.
     */
    private void enter(int connection, Player player, Array<Vector2> at) {
        players.put(connection, player);
        // A player who comes back has a new connection, but the chests it opened stay gone for it.
        recorder.reopen(world, connection, player.uid);
        var data = new Protocol.LevelData();
        data.json = LevelFormat.writeCompact(level);
        outbox.toOne(connection, data);
        if (player.respawning) graves.revive(connection, player, at, Tombstone.RESPAWN_HEALTH);
        else if (player.dead()) roster.send(connection, player, EnumSet.allOf(HeroSheet.Part.class));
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

    LevelRules rules() {
        return place.rules();
    }

    /**
     * Whether a hero lives here: a body in the world, or, in the lobby, any player whose hero is not dead for good, as
     * it comes back.
     */
    boolean hasLife() {
        for (var player : players.values())
            if (place.rules().respawns() ? !player.dead() : roster.body(player).isPresent()) return true;
        return false;
    }

    /**
     * What changes the match's level; for tests, and for systems of the match.
     */
    LevelChanger changer() {
        return changer;
    }

    /**
     * What lands the hits of the match; for tests.
     */
    HitResolver hits() {
        return hits;
    }

    /**
     * The match's own level, as it is now; for tests.
     */
    Level level() {
        return level;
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
     * One server step: where the dead stay dead, each dead player's grave stands in its room first, so this tick's
     * snapshot shows it; then every system; then, where heroes respawn, a new hero for each player whose hero died, and
     * anywhere else the heroes revived at their graves come back.
     */
    void tick(float delta) {
        boolean respawns = place.rules().respawns();
        npcs.meet(world, roster.all());
        if (!respawns) graves.place();
        world.update(delta);
        if (respawns) respawnDead();
        else graves.reviveHeld();
    }

    /**
     * Gives the player a new hero at the next of {@code spawns}, as hurt as its last one left its level, and welcomes the client to it. The client then treats
     * the hero with that id as its own; a replica of an older hero of theirs is gone from snapshots by then.
     */
    private void spawnHero(int connection, Player player, Array<Vector2> spawns) {
        var at = spawns.get(joined++ % spawns.size);
        var hero = Grounding.ground(level, player.sheet.spawn(world, at.x, at.y));
        hero.addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(connection));
        if (player.vitals != null) player.vitals.applyTo(hero);
        // The body knows better from now on (Player.vitalsNow).
        player.vitals = null;
        if (place.rules().timeStopped()) hero.addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        player.hero = hero;
        var welcome = new Protocol.Welcome();
        welcome.heroId = snapshots.assignId(hero);
        welcome.body = ++player.bodies;
        hero.getComponent(PlayerInputComponent.class).ifPresent(in -> in.body = welcome.body);
        outbox.toOne(connection, welcome);
        roster.send(connection, player, EnumSet.allOf(HeroSheet.Part.class));
    }

    /**
     * Gives the player of {@code connection} {@code amount} XP, as {@link HeroSheet#gainXp} does, dead or alive. Does
     * nothing for a player who left.
     */
    void gainXp(int connection, int amount) {
        roster.player(connection).ifPresent(player -> {
            int before = player.sheet.progress().level();
            roster.changed(connection, player, player.sheet.gainXp(amount));
            int now = player.sheet.progress().level();
            if (now == before) return;
            record.level(connection, now);
            Log.info("Server", player.name + " reached level " + now);
        });
    }

    /**
     * Whether the game must be saved now, as a hero died for good or came back, a tile of the level changed, a chest was opened, a campfire used,
     * enchantment offers were rolled or bought, an item was raised, skills were reset, or a merchant's stock was rolled or bought from since the last call:
     * closing the game must not undo any of it, nor let a chest be opened twice. Forgets it.
     */
    boolean takeSaveDue() {
        return graves.takeChanged() | recorder.takeChanged();
    }

    /**
     * Respawns each hero that died and was despawned by {@link DeathSystem}, unless it has a grave. Only on a level
     * where heroes respawn.
     */
    private void respawnDead() {
        for (var entry : players) {
            if (entry.value.dead() || world.contains(entry.value.hero)) continue;
            spawnHero(entry.key, entry.value, level.spawns());
            Log.info("Server", entry.value.name + " respawned");
        }
    }

    /**
     * The player of {@code connection} opened a door to room {@code to}.
     */
    record Crossing(int connection, RoomId to) {
    }

    /**
     * What the match does about what its systems report.
     */
    private final class Reports implements MatchSystems.Listener {
        @Override
        public void cast(int connection, double mana) {
            record.abilityUsed(connection, mana);
        }

        /**
         * Tells the client whose hero took {@code drop}, so it can show the item flying to the
         * hero, and sends its new inventory. Other clients just see the item gone from the next snapshot.
         */
        @Override
        public void pickedUp(int connection, Entity drop) {
            recorder.taken(drop);
            var message = new Protocol.PickedUp();
            message.id = drop.getComponent(NetIdComponent.class).orElseThrow().id();
            outbox.toOne(connection, message);
            roster.player(connection).ifPresent(player -> {
                roster.send(connection, player, EnumSet.of(HeroSheet.Part.INVENTORY));
                roster.body(player).ifPresent(hero -> npcs.bagGrew(connection, hero));
            });
        }

        /**
         * Gives the player of {@code connection} the {@code amount} coins its hero took from the pile with network id
         * {@code pileId}, and tells its client, so it shows them flying to its coin counter. Does nothing for a player
         * who left.
         */
        @Override
        public void taken(int connection, int pileId, int amount) {
            roster.player(connection).ifPresent(player -> {
                var gained = new Protocol.CoinsGained();
                gained.id = pileId;
                gained.amount = amount;
                outbox.toOne(connection, gained);
                record.coins(connection, amount);
                roster.send(connection, player, player.sheet.addCoins(amount));
            });
        }

        /**
         * Gives the player of {@code connection} {@code amount} XP for its share of a mob that died at {@code at}, and
         * tells its client where it came from, so the client shows XP dust flying from there. Does nothing for a player
         * who left.
         */
        @Override
        public void gainXp(int connection, int amount, Vector3 at) {
            if (!has(connection)) return;
            var gained = new Protocol.XpGained();
            gained.tick = snapshots.tick();
            gained.f = at.x;
            gained.g = at.y;
            gained.h = at.z;
            gained.amount = amount;
            outbox.toOne(connection, gained);
            record.xp(connection, amount);
            Match.this.gainXp(connection, amount);
        }

        @Override
        public boolean playing(int connection) {
            return has(connection);
        }

        @Override
        public void kill(int connection) {
            record.kill(connection);
        }

        /**
         * Records the death of the hero of {@code connection}, as it starts dying; on a level where the dead stay dead
         * its player gets a {@link Grave} where it fell.
         */
        @Override
        public void died(int connection) {
            record.death(connection);
            if (!place.rules().respawns()) roster.player(connection).ifPresent(graves::fell);
        }

        @Override
        public void done(Entity hero, Entity held) {
            held.getComponent(DoorComponent.class).ifPresent(door -> hero
                .getComponent(ClientConnectionComponent.class)
                .ifPresent(c -> crossings.add(new Crossing(c.connectionId(), door.to))));
            if (held.hasComponent(TombstoneComponent.class)) graves.held(held);
            if (held.hasComponent(CampfireComponent.class)) campfires.held(hero, held);
        }

        @Override
        public void refused(Entity hero, Txt reason) {
            hero.getComponent(ClientConnectionComponent.class).ifPresent(c -> {
                var denied = new Protocol.Denied();
                denied.reason = reason;
                outbox.toOne(c.connectionId(), denied);
            });
        }
    }
}
