package io.github.asdru22.fridium.server;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.IntMap;
import com.esotericsoftware.kryonet.Server;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.WarriorWeapons;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Chest;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.systems.ability.ArrowRainSystem;
import io.github.asdru22.fridium.systems.ability.DashSystem;
import io.github.asdru22.fridium.systems.ability.ManaSystem;
import io.github.asdru22.fridium.systems.ability.TotemSystem;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.ai.LeashSystem;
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
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.util.EnumSet;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * One level being played: its {@link World}, with every server system, and the heroes of the players in it. Mobs,
 * items and chests appear at the level's markers when it is made; each player's hero once it {@link #enter enters}.
 * Moving everyone to another level means a new match for the same players, who keep their {@link HeroSheet}s.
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
        .on(Protocol.Interact.class, (id, m) -> interact(id, m.id))
        .on(Protocol.SellItem.class, (id, m) -> sell(id, m.cell))
        .on(Protocol.DebugEnchant.class, this::debugEnchant);
    private final World world;
    private final SnapshotSystem snapshots;
    private final PickupSystem pickups;
    private final ChestSystem chests;
    /**
     * Whether this is a playtest, where testing shortcuts such as {@link Protocol.DebugEnchant} are allowed.
     */
    private final boolean playtest;
    private int joined;

    Match(Level level, Server server, IntMap<Player> players, SplittableRandom rng, boolean playtest) {
        this.level = level;
        this.playtest = playtest;
        this.server = server;
        this.players = players;
        var nav = NavGrid.of(level);
        snapshots = new SnapshotSystem(server);
        pickups = new PickupSystem(this::pickedUp);
        chests = new ChestSystem(rng);
        var hits = new HitResolver(rng);
        world = new World()
            .addSystem(new PlayerInputSystem(level))
            .addSystem(new LeashSystem())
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
            .addSystem(new DeathSystem())
            .addSystem(new MobLootSystem(rng))
            .addSystem(new XpRewardSystem(rng, this::rewardXp))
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
        var hero = player.sheet.spawn(world, at.x, at.y);
        hero.addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(connection));
        player.hero = hero;
        var welcome = new Protocol.Welcome();
        welcome.heroId = snapshots.assignId(hero);
        server.sendToTCP(connection, welcome);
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
        if (player.sheet.progress().level() > before)
            Gdx.app.log("Server", player.name + " reached level " + player.sheet.progress().level());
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
        server.sendToTCP(connection, gained);
        gainXp(connection, amount);
    }

    /**
     * Sends the client of {@code connection} the state of each changed part of its player's {@link HeroSheet}.
     */
    private void send(int connection, Player player, Set<HeroSheet.Part> changed) {
        if (changed.contains(HeroSheet.Part.SKILLS)) sendSkills(connection, player);
        if (changed.contains(HeroSheet.Part.INVENTORY)) sendInventory(connection, player);
        if (changed.contains(HeroSheet.Part.PROGRESS)) sendProgress(connection, player);
    }

    /**
     * Tells the client its player's level, XP and coins, for its HUD.
     */
    private void sendProgress(int connection, Player player) {
        var state = new Protocol.ProgressState();
        var progress = player.sheet.progress();
        state.level = progress.level();
        state.xp = progress.xp();
        state.xpToNext = progress.xpToNext();
        state.coins = progress.coins();
        server.sendToTCP(connection, state);
    }

    /**
     * Tells the client what is in every cell of its inventory.
     */
    private void sendInventory(int connection, Player player) {
        var state = new Protocol.InventoryState();
        state.cells = player.sheet.inventory().data();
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
        server.sendToTCP(connection, gained);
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
            Gdx.app.log("Server", player.name + " sold " + item.def().name() + " for " + item.def().value());
        send(connection, player, changed);
    }

    /**
     * Tells the client its skill points and unlocked skills, for its skill tree screen.
     */
    private void sendSkills(int connection, Player player) {
        var state = new Protocol.SkillState();
        state.points = player.sheet.skills().points();
        state.unlocked = player.sheet.skills().unlockedIds();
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
        if (player == null) return;
        var changed = player.sheet.unlockSkill(id, player.hero);
        if (!changed.isEmpty()) Gdx.app.log("Server", player.name + " unlocked " + id);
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
        Gdx.app.log("Server", player.name + " enchanted cell " + cell + " with " + enchant.def().name() + " "
            + enchant.level());
        return true;
    }

    /**
     * Playtest only: raises the enchantment by one level on the item in the cell, or adds it at level 1.
     */
    private void debugEnchant(int connection, Protocol.DebugEnchant message) {
        var player = players.get(connection);
        if (!playtest || player == null || message.enchant == null) return;
        EnchantmentDef def;
        try {
            def = Enchantments.get(message.enchant);
        } catch (IllegalArgumentException e) {
            return;
        }
        var item = player.sheet.inventory().get(message.cell);
        int level = Math.min(def.maxLevel(), (item == null ? 0 : item.level(def)) + 1);
        if (!enchant(connection, message.cell, new Enchant(def, level)) && item != null) {
            var conflict = item.conflict(def);
            Gdx.app.log("Server", item.def().name() + " refused " + def.name()
                + (conflict != null ? ": incompatible with " + conflict.name() : ": no room"));
        }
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
        return player != null && body(player) != null ? player : null;
    }

    /**
     * The player's hero if it is in the world, or null between a death and the respawn.
     */
    private Entity body(Player player) {
        return player.hero != null && world.contains(player.hero) ? player.hero : null;
    }
}
