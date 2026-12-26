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
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.level.CampfireComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.level.TombstoneComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.content.loot.LootTier;
import io.github.asdru22.fridium.content.loot.LootTiers;
import io.github.asdru22.fridium.content.npcs.NpcWindow;
import io.github.asdru22.fridium.content.progression.MobGrowth;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.systems.ability.BastionSystem;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.entities.Tombstone;
import io.github.asdru22.fridium.level.LevelChanger;
import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.PlayerIds;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.server.lock.DoorLocks;
import io.github.asdru22.fridium.server.route.RoomId;
import io.github.asdru22.fridium.systems.level.DoorLockSystem;
import io.github.asdru22.fridium.systems.level.MobClearSystem;
import io.github.asdru22.fridium.systems.level.StuckKeeperSystem;
import io.github.asdru22.fridium.systems.hold.HoldSystem;
import io.github.asdru22.fridium.systems.ability.AreaFlashSystem;
import io.github.asdru22.fridium.systems.ability.ArrowRainSystem;
import io.github.asdru22.fridium.systems.ability.ArtefactSystem;
import io.github.asdru22.fridium.systems.ability.CooldownSystem;
import io.github.asdru22.fridium.systems.ability.DashSystem;
import io.github.asdru22.fridium.systems.ability.LeapChainSystem;
import io.github.asdru22.fridium.systems.ability.JudgementSystem;
import io.github.asdru22.fridium.systems.ability.ManaSystem;
import io.github.asdru22.fridium.systems.ability.SanctuarySystem;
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
import io.github.asdru22.fridium.systems.npc.VisitSystem;
import io.github.asdru22.fridium.systems.physics.FacingSystem;
import io.github.asdru22.fridium.systems.physics.HopSystem;
import io.github.asdru22.fridium.systems.physics.MovementStatsSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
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
 * What differs from level to level is its {@link LevelRules}: in the lobby a dead hero comes back and nothing counts
 * for the game's {@link GameRecord}; once the run began, time also stands still there for heroes
 * ({@link TimeStoppedComponent}). Anywhere else a dead hero
 * stays dead, its player keeping its sheet with no body and watching the others, until it is revived ({@link Graves});
 * whether the game is over is for {@link Matches} to say. Tick thread only.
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
        .on(Protocol.LeaveNpc.class, (id, m) -> leaveNpc(id))
        .on(Protocol.SellItem.class, (id, m) -> sell(id, m.cell))
        .on(Protocol.DropItem.class, (id, m) -> drop(id, m.cell))
        .on(Protocol.Command.class, (id, m) -> command(id, m.line));
    private final World world;
    private final Commands commands;
    private final SnapshotSystem snapshots;
    /**
     * Changes {@link #level} for the systems that may.
     */
    private final LevelChanger changer;
    private final PickupSystem pickups;
    private final ChestSystem chests;
    /**
     * The NPCs' windows and who has one open.
     */
    private final NpcServices npcs;
    private final VisitSystem visits;
    /**
     * Players who opened a door this tick, until {@link Matches} moves them.
     */
    private final List<Crossing> crossings = new ArrayList<>();
    /**
     * The dead of this level and their graves.
     */
    private final Graves graves;
    /**
     * Where the game's statistics go; a throwaway one on a level that counts for none.
     */
    private final GameRecord record;
    private int joined;

    /**
     * A match at {@code place}, as {@code state} left it, its fights made for {@code size}, sending through
     * {@code outbox} to its players only, reporting to {@code record} unless the level's {@link LevelRules} say it counts for nothing. A door opens only with every living hero near it
     * ({@link io.github.asdru22.fridium.systems.hold.DoorRule}).
     */
    Match(Place place, LevelState state, PartySize size, Outbox outbox, SplittableRandom rng, GameRecord record) {
        this.place = place.onOwnLevel();
        this.level = this.place.level();
        this.rng = rng;
        recorder = new LevelRecorder(state, rng);
        recorder.applyChanges(level);
        this.outbox = new MatchOutbox(outbox, players);
        this.record = place.rules().recorded() ? record : new GameRecord();
        var nav = NavGrid.of(level);
        snapshots = new SnapshotSystem(this.outbox);
        changer = new LevelChanger(level, nav, change -> {
            recorder.changed(change);
            this.outbox.toAll(change.toMessage(snapshots.tick()));
        });
        pickups = new PickupSystem(this::pickedUp);
        chests = new ChestSystem(this::chestRolls, ids, (connection, chest) ->
            player(connection).ifPresent(player -> recorder.opened(chest, player.uid)));
        var hits = new HitResolver(rng, this.record);
        var campfires = new Campfires(hits.healing(), recorder, ids);
        var holds = new HoldSystem(new HoldSystem.Listener() {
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
                    Match.this.outbox.toOne(c.connectionId(), denied);
                });
            }
        });
        world = new World();
        npcs = new NpcServices(this.outbox, Map.of(NpcWindow.TRADE, trade()), handlers);
        visits = new VisitSystem(npcs);
        world
            .addSystem(new MovementStatsSystem())
            .addSystem(new CooldownSystem())
            .addSystem(new PlayerInputSystem(level, this.record::abilityUsed))
            .addSystem(new ArtefactSystem(hits))
            .addSystem(new SanctuarySystem())
            .addSystem(new LeashSystem())
            .addSystem(new EffectRuleSystem())
            .addSystem(new BastionSystem(hits))
            .addSystem(new AggroSystem())
            .addSystem(new RoamSystem(nav, rng))
            .addSystem(new ChaseSystem(nav))
            .addSystem(new StrikeSystem(rng, hits, nav))
            .addSystem(new DashSystem(level, hits))
            .addSystem(new LeapChainSystem())
            .addSystem(new HopSystem(level))
            .addSystem(new RushSystem(rng, level, hits))
            .addSystem(new PhysicsSystem(level))
            .addSystem(new SpearWallSystem())
            .addSystem(pickups)
            .addSystem(new CoinPickupSystem(level, this::coinsTaken))
            .addSystem(new ProjectileSystem(rng, level, hits))
            .addSystem(new HitReactionSystem(level))
            .addSystem(new FacingSystem())
            .addSystem(new ManaSystem())
            .addSystem(new EffectSystem())
            .addSystem(new AbsorbSystem())
            .addSystem(new AttackInputSystem(rng, hits))
            .addSystem(new FollowUpSystem(rng, hits))
            .addSystem(new ShootInputSystem(hits))
            .addSystem(new ArrowRainSystem(rng))
            .addSystem(new TotemSystem(hits))
            .addSystem(new AreaFlashSystem())
            .addSystem(new AnimationSystem())
            .addSystem(new JudgementSystem())
            .addSystem(new DeathSystem(this::died))
            .addSystem(new MobClearSystem(recorder::killed))
            .addSystem(new DoorLockSystem())
            .addSystem(new StuckKeeperSystem(level, nav))
            .addSystem(new MobLootSystem(rng, this.outbox::connections, ids))
            .addSystem(new XpRewardSystem(rng, new XpRewardSystem.Listener() {
                @Override
                public void gainXp(int connection, int amount, Vector3 at) {
                    rewardXp(connection, amount, at);
                }

                @Override
                public boolean playing(int connection) {
                    return players.containsKey(connection);
                }

                @Override
                public void kill(int connection) {
                    Match.this.record.kill(connection);
                }
            }))
            .addSystem(chests)
            .addSystem(visits)
            .addSystem(holds)
            .addSystem(snapshots);
        // The level the game starts on is no room of the run, so it has no depth.
        var growth = place.room() == null ? MobGrowth.NONE : MobGrowth.atDepth(place.room().depth());
        commands = new Commands(world, level, size, growth, tier(), rng);
        graves = new Graves(world, level, place.room(), players, this::spawnHero);

        var spawner = new MarkerSpawner(world, level, recorder, ids, size, growth, tier());
        spawner.spawn(place.doors());
        // What an NPC sells or did is kept in the room's state, which a level that counts for nothing does not save.
        if (place.rules().recorded()) spawner.spawnNpcs();
        // The level the game starts on is no room of the run, and is never locked.
        if (place.room() != null) DoorLocks.apply(world, level, place.doors());
    }

    /**
     * The loot of this level's depth; the level the game starts on, which has none, counts as the first.
     */
    private LootTier tier() {
        return LootTiers.of(place.room() == null ? 1 : place.room().depth());
    }

    /**
     * The merchants, selling items of this level's {@link #tier}.
     */
    private TradeService trade() {
        return new TradeService(world, outbox, recorder, tier().items(), new TradeService.Customers() {
            @Override
            public Optional<Player> living(int connection) {
                return livingPlayer(connection).filter(player -> !player.hero.hasComponent(DyingComponent.class));
            }

            @Override
            public void bought(int connection, Player player, Set<HeroSheet.Part> changed) {
                update(connection, player, changed);
                npcs.bagGrew(connection, player.hero);
            }
        });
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
        else if (player.dead()) send(connection, player, EnumSet.allOf(HeroSheet.Part.class));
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
            if (place.rules().respawns() ? !player.dead() : body(player).isPresent()) return true;
        return false;
    }

    /**
     * What changes the match's level; for tests, and for systems of the match.
     */
    LevelChanger changer() {
        return changer;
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
        var party = new ArrayList<Player>();
        for (var player : players.values()) party.add(player);
        npcs.meet(world, party);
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
        player(connection).ifPresent(player -> {
            send(connection, player, EnumSet.of(HeroSheet.Part.INVENTORY));
            body(player).ifPresent(hero -> npcs.bagGrew(connection, hero));
        });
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
     * Records the death of the hero of {@code connection}, as it starts dying; on a level where the dead stay dead its
     * player gets a {@link Grave} where it fell.
     */
    private void died(int connection) {
        record.death(connection);
        if (!place.rules().respawns()) player(connection).ifPresent(graves::fell);
    }

    /**
     * Whether the game must be saved now, as a hero died for good or came back, a chest was opened, a campfire used,
     * enchantment offers were rolled or bought, or a merchant's stock was rolled or bought from since the last call:
     * closing the game must not undo any of it, nor let a chest be opened twice. Forgets it.
     */
    boolean takeSaveDue() {
        return graves.takeChanged() | recorder.takeChanged();
    }

    /**
     * Random numbers for {@code chest}'s loot for the player of {@code connection} ({@link LevelRecorder#chestRolls}).
     */
    private SplittableRandom chestRolls(Entity chest, int connection) {
        return player(connection).map(player -> recorder.chestRolls(chest, player.uid)).orElse(rng);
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
            update(connection, player, changed);
        });
    }

    /**
     * Swaps two inventory cells of the player's living hero, if the items fit where they go; otherwise does nothing.
     */
    private void moveItem(int connection, int from, int to) {
        livingPlayer(connection).ifPresent(player -> update(connection, player, player.sheet.moveItem(from, to)));
    }

    /**
     * An enchanter sees every item of the living hero of {@code connection}, worn or in the bag: those none saw before
     * get their offers, which are the item's from then on, and the client is told. To be called as an enchanter's window
     * opens and whenever items were added to the bag while it is open; it never changes offers already made. Whether an
     * enchanter is in reach is for the caller to say.
     */
    void showOffers(int connection) {
        livingPlayer(connection).ifPresent(player -> {
            var changed = player.sheet.showOffers((item, twins) -> recorder.offerSeed(player.uid, item.id(), twins));
            if (changed.isEmpty()) return;
            recorder.offersRolled();
            send(connection, player, changed);
        });
    }

    /**
     * Buys offer number {@code offer}, from 0, of the item in inventory cell {@code cell} of the living hero of
     * {@code connection}, as {@link HeroSheet#buyOffer} does, and tells its client; on a worn item the hero's stats and
     * perks change at once. {@code ticket} names the offers the client saw
     * ({@link io.github.asdru22.fridium.items.Offers#ticket}), so a late or double click, or one on an item since moved,
     * buys nothing. The one way enchanting happens during play. Whether an enchanter is in reach is for the caller to
     * say.
     */
    OfferAnswer buyOffer(int connection, int cell, int offer, int ticket) {
        var found = livingPlayer(connection).filter(player -> !player.hero.hasComponent(DyingComponent.class));
        if (found.isEmpty()) return OfferAnswer.GONE;
        var player = found.get();
        var answer = player.sheet.buyOffer(cell, offer, ticket);
        if (answer != OfferAnswer.BOUGHT) return answer;
        recorder.offerBought();
        update(connection, player, HeroSheet.BOUGHT_PARTS);
        Log.info("Server", player.name + " enchanted cell " + cell + ": "
            + player.sheet.inventory().get(cell).orElseThrow().enchants());
        return answer;
    }

    /**
     * Runs a command line the player of {@code connection} typed and answers its client. Whether it may use commands is
     * for {@link Matches} to say.
     */
    private void command(int connection, String line) {
        player(connection).ifPresent(player -> {
            Log.info("Server", player.name + " typed /" + line);
            outbox.toOne(connection, commands.run(line, new Commands.Caller() {
                @Override
                public Player player() {
                    return player;
                }

                @Override
                public Entity body() {
                    return Match.this.body(player).orElse(null);
                }

                @Override
                public void changed(Set<HeroSheet.Part> parts) {
                    update(connection, player, parts);
                    if (parts.contains(HeroSheet.Part.INVENTORY))
                        Match.this.body(player).ifPresent(hero -> npcs.bagGrew(connection, hero));
                    if (parts.contains(HeroSheet.Part.PROGRESS))
                        record.level(connection, player.sheet.progress().level());
                }
            }));
        });
    }

    /**
     * The player of {@code connection} closed the window of the NPC it dealt with.
     */
    private void leaveNpc(int connection) {
        livingPlayer(connection).ifPresent(player -> visits.leave(player.hero));
    }

    /**
     * Queues the player's click on a thing in the world for {@link PickupSystem}, {@link ChestSystem} and
     * {@link VisitSystem}: each acts only on its own kind of thing, and checks reach. Doors and graves work by holding instead ({@link Protocol.Input#held}).
     */
    private void interact(int connection, int id) {
        livingPlayer(connection).ifPresent(player -> {
            pickups.request(player.hero, id);
            chests.request(player.hero, id);
            visits.request(player.hero, id);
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
