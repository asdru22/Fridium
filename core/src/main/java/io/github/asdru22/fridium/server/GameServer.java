package io.github.asdru22.fridium.server;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.IntMap;
import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.Listener;
import com.esotericsoftware.kryonet.Server;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.WarriorWeapons;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.content.skills.SkillTrees;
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
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.entities.Chest;
import io.github.asdru22.fridium.systems.net.SnapshotSystem;
import io.github.asdru22.fridium.systems.physics.FacingSystem;
import io.github.asdru22.fridium.systems.physics.HopSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Queue;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;

/**
 * The authoritative game, hosted inside the host player's process: its own {@link World}, stepped
 * {@link Network#TICK_RATE} times a second on a thread of its own, and a KryoNet server on localhost that clients
 * join, the host's own client included. The world is only touched on the tick thread: KryoNet's thread hands each
 * message over through {@link #inbox}.
 */
public final class GameServer implements Disposable {
    private static final long TICK_NANOS = TimeUnit.SECONDS.toNanos(1) / Network.TICK_RATE;
    /**
     * Ticks the loop may fall behind before it stops catching up and drops them, after a stall.
     */
    private static final int MAX_BEHIND = 5;
    private final Server server = new Server(Network.WRITE_BUFFER, Network.OBJECT_BUFFER);
    private final Queue<Runnable> inbox = new ConcurrentLinkedQueue<>();
    /**
     * Each client's player, by connection id. Tick thread only.
     */
    private final IntMap<Player> players = new IntMap<>();
    /**
     * What each client message does, by connection id. Run on the tick thread, through {@link #inbox}.
     */
    private final MessageHandlers<Integer> handlers = new MessageHandlers<Integer>()
        .on(Protocol.Join.class, (id, m) -> join(id, m.hero))
        .on(Protocol.Input.class, this::input)
        .on(Protocol.UnlockSkill.class, (id, m) -> unlockSkill(id, m.id))
        .on(Protocol.MoveItem.class, (id, m) -> moveItem(id, m.from, m.to))
        .on(Protocol.Interact.class, (id, m) -> interact(id, m.id));
    private final World world;
    private final Level level;
    /**
     * {@link #level} as sent to every client that connects.
     */
    private final Protocol.LevelData levelData = new Protocol.LevelData();
    private final SnapshotSystem snapshots;
    private final PickupSystem pickups;
    private final ChestSystem chests;
    private Thread thread;
    private volatile boolean running;
    private int joined;

    /**
     * Hosts {@code level}, sent to each client as it connects.
     */
    public GameServer(Level level) {
        this.level = level;
        levelData.json = LevelFormat.writeCompact(level);
        var rng = new SplittableRandom();
        var nav = NavGrid.of(level);
        snapshots = new SnapshotSystem(server);
        pickups = new PickupSystem(this::pickedUp);
        chests = new ChestSystem(rng);
        world = new World()
            .addSystem(new PlayerInputSystem(level))
            .addSystem(new ChaseSystem(nav))
            .addSystem(new EnemyAttackSystem(rng))
            .addSystem(new DashSystem(level))
            .addSystem(new HopSystem(level))
            .addSystem(new PhysicsSystem(level))
            .addSystem(pickups)
            .addSystem(new ProjectileSystem(rng, level))
            .addSystem(new HitReactionSystem(level))
            .addSystem(new FacingSystem())
            .addSystem(new ManaSystem())
            .addSystem(new EffectSystem())
            .addSystem(new AttackInputSystem(rng))
            .addSystem(new ShootInputSystem(level))
            .addSystem(new ArrowRainSystem(rng))
            .addSystem(new AnimationSystem())
            .addSystem(new DeathSystem())
            .addSystem(new MobLootSystem(rng))
            .addSystem(chests)
            .addSystem(snapshots);

        for (var at : level.markers(MarkerKind.MOB))
            EnemySpawner.spawn(world, level.pool(at.pool()).roll(rng), at.f(), at.g());
        for (var at : level.markers(MarkerKind.ITEM)) Item.spawn(world, WarriorWeapons.DULL_SWORD, at.f(), at.g());
        for (var at : level.markers(MarkerKind.CHEST)) Chest.spawn(world, LootTables.CHEST, at.f(), at.g());
    }

    /**
     * Opens the port on localhost and starts ticking. Throws if the port is taken, for instance by another host.
     */
    public void start() throws IOException {
        Network.register(server.getKryo());
        server.addListener(new Listener() {
            @Override
            public void connected(Connection connection) {
                // Before anything else, so the client has its world before the first snapshot.
                connection.sendTCP(levelData);
            }

            @Override
            public void disconnected(Connection connection) {
                int id = connection.getID();
                inbox.add(() -> leave(id));
            }

            @Override
            public void received(Connection connection, Object message) {
                handlers.bind(connection.getID(), message).ifPresent(inbox::add);
            }
        });
        server.start();
        try {
            server.bind(new InetSocketAddress(Network.HOST, Network.PORT), null);
        } catch (IOException e) {
            server.stop();
            throw e;
        }
        running = true;
        thread = new Thread(this::loop, "Fridium server");
        thread.setDaemon(true);
        thread.start();
    }

    private void loop() {
        long next = System.nanoTime();
        try {
            while (running) {
                for (Runnable r; (r = inbox.poll()) != null; ) r.run();
                world.update(Network.TICK);
                respawnDead();
                next += TICK_NANOS;
                long wait = next - System.nanoTime();
                if (wait > 0) TimeUnit.NANOSECONDS.sleep(wait);
                else if (-wait > MAX_BEHIND * TICK_NANOS) next = System.nanoTime();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            // Closing the port disconnects every client, which sends them back to the menu instead of freezing.
            Gdx.app.error("Server", "Tick failed, stopping", e);
            running = false;
            server.stop();
        }
    }

    private void join(int connection, HeroClass kind) {
        if (players.containsKey(connection) || kind == null) return;
        var player = new Player(kind);
        players.put(connection, player);
        spawnHero(connection, player);
        Gdx.app.log("Server", "Client " + connection + " joined as " + kind);
    }

    /**
     * Gives the player a new hero at the next hero spawn and welcomes the client to it. The client then treats the
     * hero with that id as its own; a replica of an older hero of theirs is gone from snapshots by then.
     */
    private void spawnHero(int connection, Player player) {
        var spawns = level.heroSpawns();
        var at = spawns.get(joined++ % spawns.size);
        float f = at.x, g = at.y;
        var hero = Hero.spawn(world, Heroes.of(player.kind), f, g, player.skills, player.inventory);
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
        state.cells = player.inventory.ids();
        server.sendToTCP(connection, state);
    }

    /**
     * Sends the player's inventory again after a system other than {@link #moveItem} changed it.
     */
    private void inventoryChanged(int connection) {
        var player = players.get(connection);
        if (player != null) sendInventory(connection, player);
    }

    /**
     * Tells the client whose hero took the item with network id {@code itemId}, so it can show the item flying to the
     * hero, and sends its new inventory. Other clients just see the item gone from the next snapshot.
     */
    private void pickedUp(int connection, int itemId) {
        var message = new Protocol.PickedUp();
        message.id = itemId;
        server.sendToTCP(connection, message);
        inventoryChanged(connection);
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
            Gdx.app.log("Server", "Client " + entry.key + " respawned");
        }
    }

    private void input(int connection, Protocol.Input input) {
        var player = players.get(connection);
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
                    Gdx.app.log("Server", "Client " + connection + " unlocked " + id);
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
        var player = players.get(connection);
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
        return player != null && world.contains(player.hero) ? player : null;
    }

    private void leave(int connection) {
        var player = players.remove(connection);
        if (player != null) world.despawn(player.hero);
        Gdx.app.log("Server", "Client " + connection + " left");
    }

    /**
     * Stops ticking and closes the port, disconnecting every client.
     */
    @Override
    public void dispose() {
        running = false;
        if (thread != null) {
            try {
                thread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        server.stop();
    }

    /**
     * A connected client: the hero kind it chose, its skills and items, which outlive each hero, and its current hero.
     */
    private static final class Player {
        final HeroClass kind;
        final SkillsComponent skills;
        final InventoryComponent inventory;
        Entity hero;

        Player(HeroClass kind) {
            this.kind = kind;
            this.skills = new SkillsComponent(SkillTrees.of(kind), SkillTrees.START_POINTS);
            this.inventory = InventoryComponent.starter(kind);
        }
    }
}
