package io.github.asdru22.fridium.server;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.IntMap;
import com.esotericsoftware.kryonet.Server;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.WarriorWeapons;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Chest;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.systems.ability.ArrowRainSystem;
import io.github.asdru22.fridium.systems.ability.DashSystem;
import io.github.asdru22.fridium.systems.ability.ManaSystem;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.animation.AnimationSystem;
import io.github.asdru22.fridium.systems.combat.*;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;
import io.github.asdru22.fridium.systems.inventory.ChestSystem;
import io.github.asdru22.fridium.systems.inventory.MobLootSystem;
import io.github.asdru22.fridium.systems.inventory.PickupSystem;
import io.github.asdru22.fridium.systems.net.SnapshotSystem;
import io.github.asdru22.fridium.systems.physics.FacingSystem;
import io.github.asdru22.fridium.systems.physics.HopSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.util.SplittableRandom;

/**
 * One level being played: its {@link World}, with every server system, and the heroes of the players in it. Mobs,
 * items and chests appear at the level's markers when it is made; each player's hero once it {@link #enter enters}.
 * Moving everyone to another level means a new match for the same players, who keep their skills and items.
 * Tick thread only.
 */
final class Match {
    private final Server server;
    private final Level level;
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
        .on(Protocol.Interact.class, (id, m) -> interact(id, m.id));
    private final World world;
    private final SnapshotSystem snapshots;
    private final PickupSystem pickups;
    private final ChestSystem chests;
    private int joined;

    Match(Level level, Server server, IntMap<Player> players, SplittableRandom rng) {
        this.level = level;
        this.server = server;
        this.players = players;
        var nav = NavGrid.of(level);
        snapshots = new SnapshotSystem(server);
        pickups = new PickupSystem(this::pickedUp);
        chests = new ChestSystem(rng);
        var hits = new HitResolver(rng);
        world = new World()
            .addSystem(new PlayerInputSystem(level))
            .addSystem(new ChaseSystem(nav))
            .addSystem(new EnemyAttackSystem(rng, hits))
            .addSystem(new DashSystem(level, hits))
            .addSystem(new HopSystem(level))
            .addSystem(new PhysicsSystem(level))
            .addSystem(pickups)
            .addSystem(new ProjectileSystem(rng, level, hits))
            .addSystem(new HitReactionSystem(level))
            .addSystem(new FacingSystem())
            .addSystem(new ManaSystem())
            .addSystem(new EffectSystem())
            .addSystem(new AttackInputSystem(rng, hits))
            .addSystem(new ShootInputSystem(level))
            .addSystem(new ArrowRainSystem(rng))
            .addSystem(new AnimationSystem())
            .addSystem(new DeathSystem())
            .addSystem(new MobLootSystem(rng))
            .addSystem(chests)
            .addSystem(snapshots);

        for (var at : level.markers(MarkerKind.MOB))
            EnemySpawner.spawn(world, level.pool(at.pool()).roll(rng), at.f(), at.g());
        for (var at : level.markers(MarkerKind.ITEM)) Item.spawn(world, ItemInstance.plain(WarriorWeapons.DULL_SWORD), at.f(), at.g());
        for (var at : level.markers(MarkerKind.CHEST)) Chest.spawn(world, LootTables.CHEST, at.f(), at.g());
    }

    /**
     * Sends the client of {@code connection}, which must be in {@link #players}, the level, then gives it a hero in
     * it. The level comes first, so the client has its world before the first snapshot.
     */
    void enter(int connection) {
        var data = new Protocol.LevelData();
        data.json = LevelFormat.writeCompact(level);
        server.sendToTCP(connection, data);
        spawnHero(connection, players.get(connection));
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
     * One server step: every system, then a new hero for each player whose hero died.
     */
    void tick(float delta) {
        world.update(delta);
        respawnDead();
    }

    /**
     * Gives the player a new hero at the next hero spawn and welcomes the client to it. The client then treats the
     * hero with that id as its own; a replica of an older hero of theirs is gone from snapshots by then.
     */
    private void spawnHero(int connection, Player player) {
        var spawns = level.heroSpawns();
        var at = spawns.get(joined++ % spawns.size);
        var hero = Hero.spawn(world, Heroes.of(player.kind), at.x, at.y, player.skills, player.inventory);
        hero.addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(connection));
        player.hero = hero;
        var welcome = new Protocol.Welcome();
        welcome.heroId = snapshots.assignId(hero);
        server.sendToTCP(connection, welcome);
        sendSkills(connection, player);
        sendInventory(connection, player);
    }

    /**
     * Tells the client what is in every cell of its inventory.
     */
    private void sendInventory(int connection, Player player) {
        var state = new Protocol.InventoryState();
        state.cells = player.inventory.data();
        server.sendToTCP(connection, state);
    }

    /**
     * Tells the client whose hero took the item with network id {@code itemId}, so it can show the item flying to the
     * hero, and sends its new inventory. Other clients just see the item gone from the next snapshot.
     */
    private void pickedUp(int connection, int itemId) {
        var message = new Protocol.PickedUp();
        message.id = itemId;
        server.sendToTCP(connection, message);
        var player = players.get(connection);
        if (player != null) sendInventory(connection, player);
    }

    /**
     * Tells the client its skill points and unlocked skills, for its skill tree screen.
     */
    private void sendSkills(int connection, Player player) {
        var state = new Protocol.SkillState();
        state.points = player.skills.points();
        state.unlocked = player.skills.unlockedIds();
        server.sendToTCP(connection, state);
    }

    /**
     * Respawns each hero that died and was despawned by {@link DeathSystem}.
     */
    private void respawnDead() {
        for (var entry : players) {
            if (world.contains(entry.value.hero)) continue;
            spawnHero(entry.key, entry.value);
            Gdx.app.log("Server", entry.value.name + " respawned");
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
        if (player == null || id == null) return;
        var hero = player.hero;
        hero.getComponent(StatsComponent.class).ifPresent(stats ->
            hero.getComponent(AbilitiesComponent.class).ifPresent(abilities -> {
                if (player.skills.unlockById(id, stats, abilities)) {
                    Gdx.app.log("Server", player.name + " unlocked " + id);
                    sendSkills(connection, player);
                }
            }));
    }

    /**
     * Swaps two inventory cells of the player's living hero, if the items fit where they go; otherwise does nothing.
     */
    private void moveItem(int connection, int from, int to) {
        var player = livingPlayer(connection);
        if (player == null) return;
        var hero = player.hero;
        hero.getComponent(StatsComponent.class).ifPresent(stats -> {
            if (player.inventory.move(from, to, stats)) {
                Hero.equipmentChanged(hero);
                sendInventory(connection, player);
            }
        });
    }

    /**
     * Queues the player's click on a thing in the world for {@link PickupSystem} and {@link ChestSystem}: each acts only
     * on its own kind of thing, and checks reach.
     */
    private void interact(int connection, int id) {
        var player = livingPlayer(connection);
        if (player == null) return;
        pickups.request(player.hero, id);
        chests.request(player.hero, id);
    }

    /**
     * The player of {@code connection} if its hero is in the world, or null: between a death and the respawn there is
     * no hero to change.
     */
    private Player livingPlayer(int connection) {
        var player = players.get(connection);
        return player != null && player.hero != null && world.contains(player.hero) ? player : null;
    }
}
