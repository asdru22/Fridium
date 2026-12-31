package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.combat.spawn.PetSpawner;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.npc.NpcComponent;
import io.github.asdru22.fridium.components.npc.VisitComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.pets.Pets;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.content.skills.PaladinSkills;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.start.HeroStart;
import io.github.asdru22.fridium.server.start.SkillPick;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Druids in a whole {@link Match}, asked only through what clients send.
 */
class DruidTest {
    private static final int ANN = 1, BOB = 2, STRANGER = 9;
    private static final int POINTS = 12;
    /**
     * Flat grass: the heroes appear on its left, a Druid and a blacksmith stand a tile from them, another Druid at the
     * other end.
     */
    private static final Level LEVEL = level();

    private final RecordingOutbox outbox = new RecordingOutbox(ANN, BOB);
    private final IntMap<Player> players = new IntMap<>();

    private static Level level() {
        var b = Level.builder(16, 4);
        for (int f = 0; f < 16; f++) for (int g = 0; g < 4; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        return b.mark(new Marker(MarkerKind.HERO, 1, 1))
            .place(new PlacedProp(Props.NPC, 2, 1, Npcs.DRUID.id()))
            .place(new PlacedProp(Props.NPC, 1, 2, Npcs.BLACKSMITH.id()))
            .place(new PlacedProp(Props.NPC, 14, 1, Npcs.DRUID.id())).build();
    }

    /**
     * A match in which every player of {@code connections}, a paladin with {@link #POINTS} points and the dash, more
     * health and the shield totem unlocked with some of them, has the near Druid's window open, and nothing sent yet.
     */
    private Match visiting(int... connections) {
        var match = new Match(new Place(RoomId.spine(5), LEVEL, Map.of(), null, LevelRules.RUN), new LevelState(7),
            PartySize.SOLO, outbox, new SplittableRandom(1), new GameRecord());
        for (int c : connections) {
            var start = HeroStart.basic(HeroClass.PALADIN);
            var player = new Player("pc" + c, "p" + c, HeroSheet.of(new HeroStart(start.hero(), 0, 0, 0, SkillPick.NONE,
                POINTS, start.worn(), start.bag())));
            players.put(c, player);
            match.enter(c, player);
        }
        match.tick(Network.TICK);
        for (int c : connections) {
            unlock(match, c, PaladinSkills.DASH, PaladinSkills.TOUGHNESS, PaladinSkills.SHIELD_TOTEM);
            open(match, c, npc(match, Npcs.DRUID, 0));
        }
        outbox.clear();
        match.takeSaveDue();
        return match;
    }

    private void unlock(Match match, int connection, SkillNode... nodes) {
        for (var node : nodes) {
            var unlock = new Protocol.UnlockSkill();
            unlock.id = node.id();
            match.handle(connection, unlock);
            assertTrue(skills(connection).contains(node.id()), node.id());
        }
    }

    private static int npc(Match match, NpcDef def, int index) {
        var ids = new ArrayList<Integer>();
        match.world().eachEntity(NpcComponent.class, (e, who) -> {
            if (who.def == def) ids.add(e.getComponent(NetIdComponent.class).orElseThrow().id());
        });
        return ids.get(index);
    }

    private void open(Match match, int connection, int npc) {
        var interact = new Protocol.Interact();
        interact.id = npc;
        match.handle(connection, interact);
        match.tick(Network.TICK);
        assertTrue(hero(connection).hasComponent(VisitComponent.class), "window of " + connection);
    }

    private static void reset(Match match, int connection, int npc) {
        var reset = new Protocol.ResetSkills();
        reset.npc = npc;
        match.handle(connection, reset);
    }

    /**
     * At the near Druid.
     */
    private static void reset(Match match, int connection) {
        reset(match, connection, npc(match, Npcs.DRUID, 0));
    }

    private Entity hero(int connection) {
        return players.get(connection).hero;
    }

    private void place(int connection, float f, float g) {
        var at = hero(connection).getComponent(TransformComponent.class).orElseThrow().pos;
        at.set(f, g, at.z);
    }

    private List<String> skills(int connection) {
        return List.of(players.get(connection).sheet.skills().unlockedIds());
    }

    private int points(int connection) {
        return players.get(connection).sheet.skills().points();
    }

    private HealthComponent health(int connection) {
        return hero(connection).getComponent(HealthComponent.class).orElseThrow();
    }

    private ManaComponent mana(int connection) {
        return hero(connection).getComponent(ManaComponent.class).orElseThrow();
    }

    /**
     * That the player kept its three skills, was told nothing, and that there is nothing to save.
     */
    private void assertNothingReset(Match match, int connection) {
        assertEquals(3, skills(connection).size());
        assertTrue(outbox.to(connection, Protocol.SkillState.class).isEmpty());
        assertFalse(match.takeSaveDue());
    }

    @Test
    void itGivesEveryPointBackTellsTheClientAndIsSavedAtOnce() {
        var match = visiting(ANN, BOB);
        reset(match, ANN);
        assertEquals(List.of(), skills(ANN));
        assertEquals(POINTS, points(ANN));
        assertNull(hero(ANN).getComponent(AbilitiesComponent.class).orElseThrow().get("RRR"));
        var told = outbox.to(ANN, Protocol.SkillState.class);
        assertEquals(1, told.size());
        assertEquals(0, told.getFirst().unlocked.length);
        assertEquals(POINTS, told.getFirst().points);
        assertTrue(match.takeSaveDue());
        assertNothingReset(match, BOB);
    }

    @Test
    void aSecondClickDoesNothingAndItWorksAsOftenAsOneLikes() {
        var match = visiting(ANN);
        for (int i = 0; i < 3; i++) {
            reset(match, ANN);
            assertTrue(match.takeSaveDue());
            outbox.clear();
            reset(match, ANN);
            assertTrue(outbox.to(ANN).isEmpty());
            assertFalse(match.takeSaveDue());
            assertEquals(POINTS, points(ANN));
            unlock(match, ANN, PaladinSkills.DASH, PaladinSkills.SHARP_EDGE);
            match.takeSaveDue();
        }
    }

    @Test
    void nonsenseFromAClientDoesNothing() {
        var match = visiting(ANN);
        int druid = npc(match, Npcs.DRUID, 0);
        for (int id : new int[]{-1, 0, druid + 100, Integer.MAX_VALUE, npc(match, Npcs.BLACKSMITH, 0), npc(match, Npcs.DRUID, 1)})
            reset(match, ANN, id);
        reset(match, STRANGER, druid);
        assertNothingReset(match, ANN);
    }

    @Test
    void withoutThatDruidsWindowOpenOrOutOfReachNothingIsReset() {
        var match = visiting(ANN);
        int druid = npc(match, Npcs.DRUID, 0);
        place(ANN, 6, 1);
        reset(match, ANN);
        assertNothingReset(match, ANN);
        match.tick(Network.TICK);
        place(ANN, 1, 1);
        reset(match, ANN);
        assertNothingReset(match, ANN);

        open(match, ANN, druid);
        match.handle(ANN, new Protocol.LeaveNpc());
        reset(match, ANN);
        assertNothingReset(match, ANN);

        open(match, ANN, npc(match, Npcs.BLACKSMITH, 0));
        reset(match, ANN);
        reset(match, ANN, npc(match, Npcs.BLACKSMITH, 0));
        assertNothingReset(match, ANN);
    }

    @Test
    void aDyingOrDeadHeroResetsNothing() {
        var match = visiting(ANN, BOB);
        health(ANN).hurt(Double.MAX_VALUE);
        match.tick(Network.TICK);
        reset(match, ANN);
        for (int i = 0; i < 5 * Network.TICK_RATE; i++) match.tick(Network.TICK);
        reset(match, ANN);
        assertEquals(3, skills(ANN).size());
        assertTrue(outbox.to(ANN, Protocol.SkillState.class).isEmpty());
    }

    @Test
    void cooldownsRunOn() {
        var match = visiting(ANN);
        var cooldowns = hero(ANN).getComponent(CooldownsComponent.class).orElseThrow().cooldowns;
        var dash = hero(ANN).getComponent(AbilitiesComponent.class).orElseThrow().get("RRR").id();
        cooldowns.start(dash, 9);
        reset(match, ANN);
        assertEquals(9, cooldowns.left(dash), 1e-6);
        unlock(match, ANN, PaladinSkills.DASH);
        match.tick(Network.TICK);
        assertEquals(9 - Network.TICK, cooldowns.left(dash), 1e-4, "learning it again does not make it ready");
    }

    @Test
    void petsAndTotemsGoButThoseOfOthersStay() {
        var match = visiting(ANN, BOB);
        for (int c : new int[]{ANN, BOB}) {
            hero(c).getComponent(AbilitiesComponent.class).orElseThrow().get("RRL")
                .cast(match.world(), hero(c), new Vector3(1, 0, Level.FLOOR_H));
            PetSpawner.spawn(match.world(), Pets.WOLF, hero(c), 3, 2, 1);
        }
        match.tick(Network.TICK);
        reset(match, ANN);
        match.tick(Network.TICK);
        match.world().each(TotemComponent.class, totem -> assertSame(hero(BOB), totem.owner));
        match.world().each(FollowOwnerComponent.class, pet -> assertSame(hero(BOB), pet.owner()));
        assertTrue(match.world().first(TotemComponent.class).isPresent());
        assertTrue(match.world().first(FollowOwnerComponent.class).isPresent());
    }

    @Test
    void healthAndManaDropToTheNewMaximaAndLearningAgainFillsNothing() {
        var match = visiting(ANN);
        unlock(match, ANN, PaladinSkills.DEEP_RESERVES);
        double health = health(ANN).max(), mana = mana(ANN).max();
        health(ANN).set(health);
        mana(ANN).set(mana);
        reset(match, ANN);
        assertEquals(health - 15, health(ANN).max(), 1e-6);
        assertEquals(health - 15, health(ANN).current(), 1e-6);
        assertEquals(mana - 20, mana(ANN).max(), 1e-6);
        assertEquals(mana - 20, mana(ANN).current(), 1e-6);

        health(ANN).set(40);
        mana(ANN).set(10);
        for (int i = 0; i < 5; i++) {
            unlock(match, ANN, PaladinSkills.DASH, PaladinSkills.TOUGHNESS, PaladinSkills.DEEP_RESERVES);
            assertEquals(health, health(ANN).max(), 1e-6);
            assertEquals(40, health(ANN).current(), 1e-6);
            assertEquals(10, mana(ANN).current(), 1e-6);
            reset(match, ANN);
            assertEquals(40, health(ANN).current(), 1e-6);
            assertEquals(10, mana(ANN).current(), 1e-6);
        }
    }
}
