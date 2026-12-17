package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import java.util.List;
import io.github.asdru22.fridium.combat.Healing;
import io.github.asdru22.fridium.components.ability.ArrowRainComponent;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.ProjectileSpawner;
import java.util.ArrayList;
import io.github.asdru22.fridium.components.inventory.ItemComponent;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.combat.Cooldowns;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.level.SpawnMarkerComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.combat.DeathSystem;
import io.github.asdru22.fridium.systems.level.MobClearSystem;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What stays done on a level, and how hurt a hero stays, through doors, rejoining and the save.
 */
class PersistenceTest {
    private static final int ANN = 1, BOB = 2, ANN_AGAIN = 3;
    private static final String CAVE = "cave";
    private static final Marker MOB = new Marker(MarkerKind.MOB, 2, 1, Level.PARSED_POOL);
    private final RecordingOutbox outbox = new RecordingOutbox(ANN, BOB, ANN_AGAIN);
    private final MemorySaveStore store = new MemorySaveStore();

    private static Party seated(Party party, Room room, int... connections) {
        for (int c : connections) {
            assertTrue(room.join(c, c == BOB ? "bob-pc" : "ann-pc", c == BOB ? "Bob" : "Ann").isEmpty());
            if (room.hero(c) == null) room.pick(c, c == BOB ? HeroClass.ARCHER : HeroClass.WARRIOR);
        }
        assertTrue(room.start(connections[0]));
        for (int c : connections) party.bind(c);
        return party;
    }

    private Party fresh(int... connections) {
        var room = new Room(2);
        return seated(Party.fresh(room, null, store, "game", 7, () -> 1000), room, connections);
    }

    /**
     * The saved game, read back with Ann in it.
     */
    private Party reloaded(Party party) {
        party.save();
        var room = new Room(2);
        return seated(Party.restore(room, store, store.load("game"), () -> 1000), room, ANN);
    }

    private Match match(Party party, String... rows) {
        return new Match(CAVE, Level.parse(rows), party.levelState(CAVE), outbox, new SplittableRandom(1),
            party.record(), false, connection -> true);
    }

    private Match entered(Party party, int connection, String... rows) {
        var match = match(party, rows);
        match.enter(connection, party.players().get(connection));
        return match;
    }

    private Protocol.EntityState seen(Match match, int connection, NetKind kind) {
        outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) match.tick(Network.TICK);
        return Arrays.stream(outbox.to(connection, Protocol.Snapshot.class).getLast().entities)
            .filter(e -> e.kind == kind).findFirst().orElse(null);
    }

    private static void interact(Match match, int connection, int id) {
        var interact = new Protocol.Interact();
        interact.id = id;
        match.handle(connection, interact);
        match.tick(Network.TICK);
    }

    @Test
    void aKilledMobStaysDeadAndALivingOneComesBackAlsoAfterTheSave() {
        String[] rows = {"######", "#PO.O#", "######"};
        var party = fresh(ANN);
        party.levelState(CAVE).use(MOB);
        for (var p : new Party[]{party, reloaded(party)}) {
            var match = entered(p, ANN, rows);
            assertNotNull(seen(match, ANN, NetKind.ACTOR), "the other mob lives");
            assertEquals(1, Arrays.stream(outbox.to(ANN, Protocol.Snapshot.class).getLast().entities)
                .filter(e -> e.kind == NetKind.ACTOR).count());
            match.leave(ANN);
        }
    }

    @Test
    void aMobIsRememberedAsSoonAsItStartsDying() {
        var party = fresh(ANN);
        var world = new World()
            .addSystem(new DeathSystem())
            .addSystem(new MobClearSystem(party.levelState(CAVE)::use));
        var orc = EnemySpawner.spawn(world, Enemies.ORC, 2, 1)
            .addComponent(SpawnMarkerComponent.class,
                new SpawnMarkerComponent(MOB));
        world.update(Network.TICK);
        assertFalse(party.levelState(CAVE).used(MOB));
        orc.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
        world.update(Network.TICK);
        assertTrue(party.levelState(CAVE).used(MOB));
    }

    @Test
    void aTakenItemStaysTaken() {
        String[] rows = {"#####", "#PI.#", "#####"};
        var party = fresh(ANN);
        var match = entered(party, ANN, rows);
        int item = seen(match, ANN, NetKind.ITEM).id;
        for (int i = 0; i < Network.TICK_RATE; i++) match.tick(Network.TICK);
        interact(match, ANN, item);
        match.leave(ANN);
        assertNull(seen(entered(party, ANN, rows), ANN, NetKind.ITEM));
        assertNull(seen(entered(reloaded(party), ANN, rows), ANN, NetKind.ITEM));
    }

    @Test
    void aChestStaysOpenedForItsPlayerOnANewConnectionAndClosedForTheOthers() {
        var party = fresh(ANN, BOB);
        var match = match(party, "#####", "#PC.#", "#####");
        match.enter(ANN, party.players().get(ANN));
        match.enter(BOB, party.players().get(BOB));
        interact(match, ANN, seen(match, ANN, NetKind.CHEST).id);
        assertNull(seen(match, ANN, NetKind.CHEST));

        var ann = match.leave(ANN).orElseThrow();
        match.enter(ANN_AGAIN, ann);
        assertNull(seen(match, ANN_AGAIN, NetKind.CHEST), "no second roll for rejoining");
        assertNotNull(seen(match, BOB, NetKind.CHEST));
        assertNull(seen(entered(reloaded(party), ANN, "#####", "#PC.#", "#####"), ANN, NetKind.CHEST));
    }

    private static <T extends Component> T of(Party party, Class<T> type) {
        return party.players().get(ANN).hero.getComponent(type).orElseThrow();
    }

    @Test
    void aHeroComesBackAsHurtAsItLeft() {
        String[] rows = {"#####", "#.P.#", "#####"};
        var party = fresh(ANN);
        var match = entered(party, ANN, rows);
        of(party, HealthComponent.class).set(40);
        of(party, ManaComponent.class).set(15);
        of(party, CooldownsComponent.class).cooldowns.set(Cooldowns.artefact(1), 5, 9);
        double damage = of(party, StatsComponent.class).value(Stat.DAMAGE);
        of(party, EffectsComponent.class).resume(of(party, StatsComponent.class), Effects.STRENGTH, 3, 10);

        // Saved while playing, with the body still there.
        var back = reloaded(party);
        match.leave(ANN);
        entered(party, ANN, rows);
        entered(back, ANN, rows);
        for (var p : new Party[]{party, back}) {
            assertEquals(40, of(p, HealthComponent.class).current());
            assertEquals(15, of(p, ManaComponent.class).current());
            assertEquals(5, of(p, CooldownsComponent.class).cooldowns.left(Cooldowns.artefact(1)));
            assertEquals(9, of(p, CooldownsComponent.class).cooldowns.total(Cooldowns.artefact(1)));
            var effect = of(p, EffectsComponent.class).active().getFirst();
            assertSame(Effects.STRENGTH, effect.def);
            assertEquals(3, effect.remaining());
            assertEquals(10, effect.duration());
            assertTrue(of(p, StatsComponent.class).value(Stat.DAMAGE) >= damage);
        }
    }

    @Test
    void aDeathOutsideTheLobbyIsWorthSavingOnce() {
        var party = fresh(ANN);
        var match = entered(party, ANN, "#####", "#.P.#", "#####");
        match.tick(Network.TICK);
        assertFalse(match.takeSaveDue());
        of(party, HealthComponent.class).hurt(Double.MAX_VALUE);
        match.tick(Network.TICK);
        assertTrue(match.takeSaveDue());
        assertFalse(match.takeSaveDue());
        assertNull(party.toSave().heroes[0].vitals);
    }

    @Test
    void aChestRollsTheSameAfterTheSaveIsReloaded() {
        String[] rows = {"#####", "#PC.#", "#####"};
        var party = fresh(ANN);
        var back = reloaded(party);
        var first = chestLoot(entered(party, ANN, rows));
        assertEquals(first, chestLoot(entered(back, ANN, rows)));
    }

    @Test
    void openingAChestIsSavedAtOnce() {
        var match = entered(fresh(ANN), ANN, "#####", "#PC.#", "#####");
        match.tick(Network.TICK);
        assertFalse(match.takeSaveDue());
        chestLoot(match);
        assertTrue(match.takeSaveDue(), "so closing the game never opens it a second time");
        assertFalse(match.takeSaveDue());
    }

    /**
     * Opens the chest of {@code match} as Ann; the ids of what came out.
     */
    private List<String> chestLoot(Match match) {
        interact(match, ANN, seen(match, ANN, NetKind.CHEST).id);
        var items = new ArrayList<String>();
        match.world().each(ItemComponent.class, item -> items.add(item.item.def().id()));
        return items;
    }

    @Test
    void theLobbyHasNoDummyOnceTheRunBegan() {
        var party = fresh(ANN);
        assertFalse(party.levelState(MapFiles.LOBBY).used(MOB));
        party.reached(party.players().get(ANN), CAVE);
        assertTrue(party.levelState(MapFiles.LOBBY).used(MOB));
        assertTrue(reloaded(party).levelState(MapFiles.LOBBY).used(MOB), "nor in a reloaded game");
        assertEquals(0, party.toSave().levels.length);
    }

    @Test
    void whatAHeroBroughtLeavesWithItAndTheRestStays() {
        var party = fresh(ANN, BOB);
        var match = match(party, "#####", "#.P.#", "#####");
        match.enter(ANN, party.players().get(ANN));
        match.enter(BOB, party.players().get(BOB));
        var world = match.world();
        var ann = party.players().get(ANN).hero;
        var bob = party.players().get(BOB).hero;
        var orc = EnemySpawner.spawn(world, Enemies.ORC, 3, 1);
        var totem = world.spawn().addComponent(TotemComponent.class, new TotemComponent(Totems.SHIELD, ann));
        var gone = List.of(totem, arrow(world, ann), arrow(world, totem), world.spawn()
            .addComponent(ArrowRainComponent.class, new ArrowRainComponent(ann, 3, 1, 0, null)));
        var stays = List.of(arrow(world, bob), arrow(world, orc));
        match.leave(ANN);
        world.update(0);
        for (var e : gone) assertFalse(world.contains(e));
        for (var e : stays) assertTrue(world.contains(e));
    }

    private static Entity arrow(World world, Entity shooter) {
        return ProjectileSpawner.spawn(world, Projectiles.ARROW, shooter, new Vector3(2, 1, 5), new Vector3(),
            new Vector2(1, 0), 0, null);
    }

    @Test
    void nothingHealsAHeroInTheLobby() {
        var healing = new Healing(new GameRecord());
        var hero = new World().spawn().addComponent(HealthComponent.class, new HealthComponent(100));
        hero.getComponent(HealthComponent.class).orElseThrow().set(40);
        hero.addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        healing.heal(null, hero, 25);
        assertEquals(40, hero.getComponent(HealthComponent.class).orElseThrow().current());
    }

    @Test
    void theSeedIsSavedAndDecidesEachMarkersRolls() {
        var party = fresh(ANN);
        long roll = party.levelState(CAVE).rng(MOB, "mob").nextLong();
        assertEquals(roll, party.levelState(CAVE).rng(MOB, "mob").nextLong());
        assertEquals(roll, reloaded(party).levelState(CAVE).rng(MOB, "mob").nextLong(), "an untouched level too");
        party.levelState(CAVE).use(MOB);
        assertEquals(roll, reloaded(party).levelState(CAVE).rng(MOB, "mob").nextLong());
        assertNotEquals(roll, party.levelState("other").rng(MOB, "mob").nextLong());
        assertNotEquals(roll, party.levelState(CAVE).rng(new Marker(MarkerKind.CHEST, 1, 2), "mob").nextLong());
        assertNotEquals(roll, party.levelState(CAVE).rng(MOB, "loot").nextLong(), "each roll of a marker is its own");
    }

    @Test
    void onlyChangedLevelsAreSavedAndNeverTheLobby() {
        var party = fresh(ANN);
        party.levelState(CAVE);
        party.levelState(MapFiles.LOBBY).use(MOB);
        assertEquals(0, party.toSave().levels.length);
        assertFalse(party.levelState(MapFiles.LOBBY).used(MOB));
        party.levelState(CAVE).use(MOB);
        assertEquals(1, party.toSave().levels.length);
    }
}
