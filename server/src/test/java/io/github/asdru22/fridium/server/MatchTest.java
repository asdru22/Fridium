package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.content.skills.ArcherSkills;
import io.github.asdru22.fridium.content.skills.PaladinSkills;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.net.SentProps;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.Exit;
import io.github.asdru22.fridium.server.start.HeroStart;
import io.github.asdru22.fridium.server.start.Presets;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class MatchTest {
    private static final int ME = 1;
    private static final int STRANGER = 2;
    private static final int FRIEND = 3;
    /**
     * The room every match of these tests is, and where its doors lead.
     */
    private static final RoomId ROOM = RoomId.spine(1), NEXT = RoomId.spine(2);
    /**
     * Ticks a dying hero takes at most before it is despawned; far more than the death animation.
     */
    private static final int DEATH_TICKS = 10 * Network.TICK_RATE;
    private final RecordingOutbox outbox = new RecordingOutbox(ME, FRIEND);
    private final IntMap<Player> players = new IntMap<>();
    private final GameRecord record = new GameRecord();

    /**
     * A lobby match on an empty room with only {@link #ME} in it, already entered.
     */
    private Match entered() {
        return entered("#####", "#.P.#", "#####");
    }

    private Match entered(String... rows) {
        return entered(true, rows);
    }

    /**
     * A match outside the lobby, or in it, on an empty room with each of {@code connections} in it, already entered.
     */
    private Match game(boolean lobby, int... connections) {
        var heroes = HeroClass.values();
        for (int i = 0; i < connections.length; i++) {
            var sheet = HeroSheet.of(HeroStart.basic(heroes[i % heroes.length]));
            players.put(connections[i], new Player("pc" + connections[i], "p" + connections[i], sheet));
            record.join(connections[i], "pc" + connections[i], "p" + connections[i], heroes[i % heroes.length], 0);
        }
        var match = new Match(place(Level.parse("#####", "#.P.#", "#####"), lobby), new LevelState(7), PartySize.SOLO, outbox,
            new SplittableRandom(1), record);
        for (int connection : connections) match.enter(connection, players.get(connection));
        return match;
    }

    /**
     * {@code level} as room {@link #ROOM}, its doors leading to {@link #NEXT}.
     */
    private static Place place(Level level, boolean lobby) {
        var doors = new LinkedHashMap<PlacedProp, Exit>();
        for (var door : level.props(Props.DOOR)) doors.put(door, new Exit(Exit.Way.MAIN, NEXT));
        return new Place(ROOM, level, doors, null, lobby ? LevelRules.LOBBY : LevelRules.RUN);
    }

    private Match entered(boolean lobby, String... rows) {
        players.put(ME, new Player("me-pc", "me", HeroSheet.of(HeroStart.basic(HeroClass.values()[0]))));
        var match = new Match(place(Level.parse(rows), lobby), new LevelState(7), PartySize.SOLO, outbox, new SplittableRandom(1),
            record);
        match.enter(ME, me());
        return match;
    }

    private static void kill(Player player) {
        player.hero.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
    }

    private Player me() {
        return players.get(ME);
    }

    /**
     * Puts a plain helmet in the bag and returns its cell.
     */
    private int storeHelmet() {
        var item = ItemInstance.plain(TestItems.HELMET);
        var inventory = me().sheet.inventory();
        assertTrue(inventory.store(item));
        for (int i = 0; i < InventoryComponent.CELLS; i++) if (inventory.get(i).filter(found -> found == item).isPresent()) return i;
        throw new AssertionError("Helmet not stored");
    }

    @Test
    void enteringSendsTheLevelThenTheHeroThenTheWholeSheet() {
        entered();
        assertEquals(List.of(Protocol.LevelData.class, Protocol.Welcome.class, Protocol.SkillState.class,
            Protocol.InventoryState.class, Protocol.ProgressState.class), outbox.kindsTo(ME));
        assertNotNull(me().hero);
    }

    @Test
    void aDeadHeroIsReplacedAndTheClientWelcomedToTheNewOne() {
        var match = entered();
        var first = me().hero;
        int firstId = outbox.to(ME, Protocol.Welcome.class).getFirst().heroId;
        outbox.clear();
        first.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
        for (int i = 0; i < DEATH_TICKS && outbox.to(ME, Protocol.Welcome.class).isEmpty(); i++) match.tick(Network.TICK);

        var welcomes = outbox.to(ME, Protocol.Welcome.class);
        assertEquals(1, welcomes.size());
        assertNotEquals(firstId, welcomes.getFirst().heroId);
        assertNotSame(first, me().hero);
    }

    @Test
    void sellingPaysAndSendsTheInventoryAndCoins() {
        var match = entered();
        int cell = storeHelmet();
        outbox.clear();

        var sell = Asks.sell(me(), cell);
        assertTrue(match.handle(ME, sell));

        assertTrue(me().sheet.inventory().get(cell).isEmpty());
        assertEquals(TestItems.HELMET.value(), me().sheet.progress().coins());
        assertEquals(List.of(Protocol.InventoryState.class, Protocol.ProgressState.class), outbox.kindsTo(ME));
    }

    @Test
    void messagesFromAConnectionWithNoPlayerChangeNothing() {
        var match = entered();
        int cell = storeHelmet();
        outbox.clear();
        var sell = Asks.sell(me(), cell);
        assertTrue(match.handle(STRANGER, sell));
        assertTrue(me().sheet.inventory().get(cell).isPresent());
        assertTrue(outbox.to(ME).isEmpty());
        assertTrue(outbox.to(STRANGER).isEmpty());
    }

    @Test
    void movingAnItemSwapsTheCellsAndSendsTheInventory() {
        var match = entered();
        int from = storeHelmet();
        int to = from + 1;
        outbox.clear();

        var move = new Protocol.MoveItem();
        move.from = from;
        move.to = to;
        match.handle(ME, move);

        assertTrue(me().sheet.inventory().get(from).isEmpty());
        assertTrue(me().sheet.inventory().get(to).isPresent());
        assertEquals(List.of(Protocol.InventoryState.class), outbox.kindsTo(ME));
    }

    @Test
    void movingAnItemIntoASlotThatDoesNotTakeItSendsNothing() {
        var match = entered();
        int from = storeHelmet();
        outbox.clear();

        var move = new Protocol.MoveItem();
        move.from = from;
        move.to = InventoryComponent.slotCell(EquipSlot.BOOTS);
        match.handle(ME, move);

        assertTrue(me().sheet.inventory().get(from).isPresent());
        assertTrue(outbox.to(ME).isEmpty());
    }

    @Test
    void unlockingASkillSpendsPointsAndSendsTheSkills() {
        var match = entered();
        match.gainXp(ME, 1_000_000);
        int points = me().sheet.skills().points();
        outbox.clear();

        var unlock = new Protocol.UnlockSkill();
        unlock.id = PaladinSkills.DASH.id();
        match.handle(ME, unlock);

        assertTrue(me().sheet.skills().has(PaladinSkills.DASH));
        assertEquals(points - PaladinSkills.DASH.cost(), me().sheet.skills().points());
        assertEquals(List.of(Protocol.SkillState.class), outbox.kindsTo(ME));
    }

    @Test
    void aSkillWithManaRaisesTheLivingHerosPool() {
        players.put(ME, new Player("me-pc", "me", HeroSheet.of(HeroStart.basic(HeroClass.ARCHER))));
        var match = new Match(place(Level.parse("#####", "#.P.#", "#####"), false), new LevelState(7), PartySize.SOLO, outbox,
            new SplittableRandom(1), record);
        match.enter(ME, me());
        match.gainXp(ME, 1_000_000);
        double before = me().hero.getComponent(ManaComponent.class).orElseThrow().max();
        for (var skill : List.of(ArcherSkills.ARROW_RAIN, ArcherSkills.LIGHT_FEET, ArcherSkills.DEEP_FOCUS)) {
            var unlock = new Protocol.UnlockSkill();
            unlock.id = skill.id();
            match.handle(ME, unlock);
            assertTrue(me().sheet.skills().has(skill), skill.id());
        }
        assertEquals(before + 20, me().hero.getComponent(ManaComponent.class).orElseThrow().max(), 1e-6);
    }

    @Test
    void clickingAnItemInReachPicksItUp() {
        var match = entered("#####", "#PI.#", "#####");
        // A new item cannot be taken for half a second.
        for (int i = 0; i < Network.TICK_RATE; i++) match.tick(Network.TICK);
        int itemId = -1;
        for (int to : new int[]{RecordingOutbox.ALL, ME})
            for (var snapshot : outbox.to(to, Protocol.Snapshot.class))
                for (var e : snapshot.entities) if (e.kind == NetKind.ITEM) itemId = e.id;
        assertNotEquals(-1, itemId, "item in no snapshot");
        outbox.clear();

        var interact = new Protocol.Interact();
        interact.id = itemId;
        match.handle(ME, interact);
        match.tick(Network.TICK);

        assertEquals(itemId, outbox.to(ME, Protocol.PickedUp.class).getFirst().id);
        var inventory = me().sheet.inventory();
        boolean stored = false;
        for (int i = 0; i < InventoryComponent.BAG; i++)
            stored |= !inventory.isEmpty(i);
        assertTrue(stored);
    }

    @Test
    void aDroppedItemLeavesTheBagAndAnotherPlayerCanTakeIt() {
        var match = game(false, ME, FRIEND);
        int cell = storeHelmet();
        outbox.clear();

        var drop = Asks.drop(me(), cell);
        assertTrue(match.handle(ME, drop));

        assertTrue(me().sheet.inventory().get(cell).isEmpty());
        assertEquals(List.of(Protocol.InventoryState.class), outbox.kindsTo(ME));

        // Lands, and may be taken after half a second.
        for (int i = 0; i < Network.TICK_RATE; i++) match.tick(Network.TICK);
        int itemId = -1;
        for (int to : new int[]{RecordingOutbox.ALL, FRIEND})
            for (var snapshot : outbox.to(to, Protocol.Snapshot.class))
                for (var e : snapshot.entities) if (e.kind == NetKind.ITEM) itemId = e.id;
        assertNotEquals(-1, itemId, "item in no snapshot");

        var interact = new Protocol.Interact();
        interact.id = itemId;
        match.handle(FRIEND, interact);
        match.tick(Network.TICK);

        assertEquals(itemId, outbox.to(FRIEND, Protocol.PickedUp.class).getFirst().id);
    }

    @Test
    void aDyingHeroDropsNothing() {
        var match = game(false, ME);
        int cell = storeHelmet();
        kill(me());
        match.tick(Network.TICK);
        outbox.clear();

        var drop = Asks.drop(me(), cell);
        match.handle(ME, drop);

        assertTrue(me().sheet.inventory().get(cell).isPresent());
        assertTrue(outbox.to(ME).isEmpty());
    }

    @Test
    void aPlayerWithoutABodyCannotSell() {
        var match = game(false, ME, FRIEND);
        int cell = storeHelmet();
        // No body in the world, as after a death outside the lobby.
        kill(me());
        for (int i = 0; i < DEATH_TICKS; i++) match.tick(Network.TICK);
        outbox.clear();

        var sell = Asks.sell(me(), cell);
        match.handle(ME, sell);

        assertTrue(me().sheet.inventory().get(cell).isPresent());
        assertTrue(outbox.to(ME).isEmpty());
    }

    @Test
    void xpForAPlayerWhoLeftIsDropped() {
        var match = entered();
        assertSame(me(), match.leave(ME).orElseThrow());
        outbox.clear();
        match.gainXp(ME, 100);
        match.tick(Network.TICK);
        assertTrue(outbox.to(ME).isEmpty(), "no XP, no respawn");
    }

    @Test
    void outsideTheLobbyADeadHeroStaysDead() {
        var match = game(false, ME);
        outbox.clear();
        kill(me());
        for (int i = 0; i < DEATH_TICKS; i++) match.tick(Network.TICK);
        assertTrue(outbox.to(ME, Protocol.Welcome.class).isEmpty(), "no respawn");
        assertFalse(match.hasLife());
        assertEquals(1, record.summary().players[0].deaths);
    }

    @Test
    void theLobbyLivesOnAfterADeathAndRecordsNothing() {
        var match = game(true, ME);
        kill(me());
        for (int i = 0; i < DEATH_TICKS; i++) match.tick(Network.TICK);
        assertTrue(match.hasLife());
        assertEquals(0, record.summary().players[0].deaths, "nothing in the lobby is recorded");
    }

    @Test
    void leavingTakesTheBodyAndSendsTheLevelOnlyToItsPlayers() {
        var match = game(false, ME, FRIEND);
        match.tick(Network.TICK);
        var friend = match.leave(FRIEND).orElseThrow();
        assertNull(friend.hero);
        assertFalse(match.has(FRIEND));
        outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) match.tick(Network.TICK);
        assertFalse(outbox.to(ME, Protocol.Snapshot.class).isEmpty());
        assertTrue(outbox.to(FRIEND).isEmpty(), "a player gone from the level hears nothing of it");
        assertTrue(outbox.to(RecordingOutbox.ALL).isEmpty(), "never to every client of the server");
    }

    /**
     * The one hero in the newest snapshot, after the match ran long enough to send one.
     */
    private Protocol.EntityState heroAfter(Match match, Protocol.Input input) {
        Asks.input(match, ME, input);
        for (int i = 0; i < 2 * Network.SNAPSHOT_EVERY + 1; i++) match.tick(Network.TICK);
        Protocol.EntityState hero = null;
        for (int to : new int[]{RecordingOutbox.ALL, ME})
            for (var snapshot : outbox.to(to, Protocol.Snapshot.class))
                for (var e : snapshot.entities) if (e.kind == NetKind.HERO) hero = e;
        assertNotNull(hero, "hero in no snapshot");
        return hero;
    }

    @Test
    void aGuardRaisedByItsComboReachesClientsUntilTheHeroAttacks() {
        players.put(ME, new Player("me-pc", "me", HeroSheet.of(Presets.MAXED.startFor(HeroClass.PALADIN))));
        var match = new Match(place(Level.parse("#####", "#.P.#", "#####"), false), new LevelState(7), PartySize.SOLO, outbox,
            new SplittableRandom(1), record);
        match.enter(ME, me());
        var idle = heroAfter(match, new Protocol.Input());
        assertFalse(idle.facesAim);

        var cast = new Protocol.Input();
        cast.combo = "RLR";
        var guarding = heroAfter(match, cast);
        assertTrue(guarding.facesAim);
        assertEquals(List.of(Effects.GUARDING.id()), List.of(guarding.effects));
        assertTrue(guarding.moveSpeed < idle.moveSpeed);

        var attack = new Protocol.Input();
        attack.attacks = 1;
        var after = heroAfter(match, attack);
        assertNotEquals(guarding.attackSeq, after.attackSeq);
        assertFalse(after.facesAim);
        assertNull(after.effects);
        assertEquals(idle.moveSpeed, after.moveSpeed);
    }

    @Test
    void anInterceptCastByItsComboLandsThenGivesTwoFreeOnesForAKill() {
        players.put(ME, new Player("me-pc", "me", HeroSheet.of(Presets.MAXED.startFor(HeroClass.PALADIN))));
        var match = new Match(place(Level.parse("#########", "#.P....O#", "#########"), false), new LevelState(7), PartySize.SOLO,
            outbox, new SplittableRandom(1), record);
        match.enter(ME, me());
        match.tick(Network.TICK);
        var orc = match.world().find(AggroComponent.class, HealthComponent.class, (e, a, h) -> true).orElseThrow();
        orc.getComponent(HealthComponent.class).orElseThrow().set(1);
        var mana = me().hero.getComponent(ManaComponent.class).orElseThrow();

        double before = mana.current();
        var leaping = leapAt(match, 6);
        assertTrue(leaping.dashLeft > 0);
        assertTrue(leaping.vh > 0, "it rises");
        assertTrue(mana.current() < before);
        var landed = heroAfter(match, new Protocol.Input(), 2f);
        assertEquals(0, landed.dashLeft);
        assertTrue(List.of(landed.effects).contains(Effects.BODYGUARD.id()));
        assertFalse(Combat.alive(orc));

        for (int free = 1; free <= 2; free++) {
            mana.set(0);
            assertTrue(leapAt(match, 2).dashLeft > 0, "free leap " + free);
            heroAfter(match, new Protocol.Input(), 2f);
        }
        mana.set(0);
        assertEquals(0, leapAt(match, 2).dashLeft, "there is no third");
    }

    private Protocol.EntityState leapAt(Match match, float f) {
        var leap = new Protocol.Input();
        leap.combo = "RRR";
        leap.aimF = f;
        leap.aimG = 1;
        return heroAfter(match, leap, .1f);
    }

    /**
     * {@link #heroAfter(Match, Protocol.Input)}, but after at least {@code seconds}, however often snapshots come.
     */
    private Protocol.EntityState heroAfter(Match match, Protocol.Input input, float seconds) {
        var hero = heroAfter(match, input);
        int step = 2 * Network.SNAPSHOT_EVERY + 1;
        for (int ticks = step; ticks < seconds * Network.TICK_RATE; ticks += step)
            hero = heroAfter(match, new Protocol.Input());
        return hero;
    }

    /**
     * {@link #heroAfter(Match, Protocol.Input, float)} for an archer aiming at f = 6.
     */
    private Protocol.EntityState archerAfter(Match match, String combo, int attacks, float seconds) {
        var input = new Protocol.Input();
        input.combo = combo;
        input.attacks = attacks;
        input.aimF = 6;
        input.aimG = 1;
        return heroAfter(match, input, seconds);
    }

    private Match archery(Player archer) {
        players.put(ME, archer);
        var match = new Match(place(Level.parse("#########", "#P......#", "#########"), false), new LevelState(7),
            PartySize.SOLO, outbox, new SplittableRandom(1), record);
        match.enter(ME, archer);
        match.tick(Network.TICK);
        return match;
    }

    @Test
    void anEternalLightShinesAtOnceAndLetsOtherAbilitiesBeCastUntilAClick() {
        var match = archery(new Player("me-pc", "me", HeroSheet.of(Presets.DEADEYE.startFor(HeroClass.ARCHER))));
        assertEquals(0, archerAfter(match, null, 0, 0).charge);
        var shining = archerAfter(match, "RLL", 0, 0);
        assertNotNull(shining.beam);
        assertEquals(0, shining.charge);
        assertTrue(shining.facesAim);

        var still = archerAfter(match, "RRL", 0, 0.5f);
        assertTrue(still.beam[3] > shining.beam[3], "grows on");
        var casts = outbox.to(ME, Protocol.CastResult.class).stream().map(cast -> cast.outcome).toList();
        assertEquals(List.of(Protocol.CastResult.Outcome.CAST, Protocol.CastResult.Outcome.CAST), casts);

        var after = archerAfter(match, null, 1, 0);
        assertNull(after.beam);
        assertFalse(after.facesAim);
    }

    @Test
    void anEternalLightEndsBehindADoor() {
        var archer = new Player("me-pc", "me", HeroSheet.of(Presets.DEADEYE.startFor(HeroClass.ARCHER)));
        var match = archery(archer);
        assertNotNull(archerAfter(match, "RLL", 0, 0.5f).beam);
        match.leave(ME);
        var behind = archery(archer);
        var after = archerAfter(behind, null, 0, 0);
        assertNull(after.beam);
        assertFalse(after.facesAim);
    }

    /**
     * Network id of the door in the newest snapshots.
     */
    private Protocol.EntityState door() {
        Protocol.EntityState door = null;
        for (int to : new int[]{RecordingOutbox.ALL, ME})
            for (var snapshot : outbox.to(to, Protocol.Snapshot.class))
                for (var e : snapshot.entities) if (SentProps.is(e, Props.DOOR)) door = e;
        assertNotNull(door, "door in no snapshot");
        return door;
    }

    /**
     * Holds the button on the door with network id {@code id} for {@code seconds}, as {@code connection}'s player.
     */
    private static void hold(Match match, int connection, int id, float seconds) {
        var input = new Protocol.Input();
        input.held = id;
        Asks.input(match, connection, input);
        for (int i = 0; i < Math.round(seconds * Network.TICK_RATE); i++) match.tick(Network.TICK);
    }

    @Test
    void holdingAnOpenDoorInReachLeadsWhereItsMarkerSays() {
        var match = entered("#####", "#PD.#", "#####");
        match.tick(Network.TICK);
        assertTrue(match.takeCrossings().isEmpty());
        hold(match, ME, door().id, 1.5f);
        assertEquals(List.of(new Match.Crossing(ME, NEXT)), match.takeCrossings());
        assertTrue(match.takeCrossings().isEmpty(), "taken once");
    }

    @Test
    void aDoorWaitingForSomeoneStaysShutAndSaysForWhom() {
        var match = entered("#####", "#PD.#", "#####");
        match.await(List.of("Bob"));
        match.tick(Network.TICK);
        assertArrayEquals(new String[]{"Bob"}, door().waiting);
        hold(match, ME, door().id, 1.5f);
        assertTrue(match.takeCrossings().isEmpty());

        match.await(List.of());
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) match.tick(Network.TICK);
        assertArrayEquals(new String[0], door().waiting);
        hold(match, ME, door().id, 1.5f);
        assertEquals(1, match.takeCrossings().size());
    }

    @Test
    void aDoorOutOfReachStaysShut() {
        var match = entered("########", "#P....D#", "########");
        match.tick(Network.TICK);
        hold(match, ME, door().id, 1.5f);
        assertTrue(match.takeCrossings().isEmpty());
    }

    @Test
    void aDoorWaitsForTheWholePartyAndSaysSoOnce() {
        players.put(FRIEND, new Player("friend-pc", "friend", HeroSheet.of(HeroStart.basic(HeroClass.values()[0]))));
        var match = entered("##########", "#PD......#", "##########");
        match.enter(FRIEND, players.get(FRIEND));
        var friend = players.get(FRIEND).hero.getComponent(TransformComponent.class).orElseThrow().pos;
        friend.x = 8;
        match.tick(Network.TICK);
        hold(match, ME, door().id, 2);
        assertTrue(match.takeCrossings().isEmpty(), "the friend is too far");
        var denied = outbox.to(ME, Protocol.Denied.class);
        assertEquals(1, denied.size());
        assertEquals(Txt.DOOR_GATHER, denied.getFirst().reason);

        friend.x = 3;
        hold(match, ME, door().id, 1.5f);
        assertEquals(1, match.takeCrossings().size());
    }

    @Test
    void aHeroDyingOutsideTheLobbyLeavesAGraveWhereItFell() {
        var match = game(false, ME, FRIEND);
        var at = me().hero.getComponent(TransformComponent.class)
            .orElseThrow().pos.cpy();
        kill(me());
        match.tick(Network.TICK);
        var grave = me().grave;
        assertNotNull(grave);
        assertEquals(ROOM, grave.room());
        assertEquals(at.x, grave.f(), 0.5f);
        assertEquals(at.y, grave.g(), 0.5f);
    }

    @Test
    void aDeadHeroGetsNoBodyInTheLobbyAndItsPlayerWatches() {
        players.put(ME, new Player("me-pc", "me", HeroSheet.of(HeroStart.basic(HeroClass.values()[0])),
            new Grave(ROOM, 1, 1, 1)));
        var match = new Match(Place.start(Level.parse("#####", "#.P.#", "#####"), ROOM, LevelRules.LOBBY),
            new LevelState(7), PartySize.SOLO, outbox, new SplittableRandom(1), record);
        match.enter(ME, me());
        for (int i = 0; i < DEATH_TICKS; i++) match.tick(Network.TICK);
        assertTrue(outbox.to(ME, Protocol.Welcome.class).isEmpty(), "never spawned, never respawned");
        assertEquals(List.of(Protocol.LevelData.class, Protocol.SkillState.class, Protocol.InventoryState.class,
            Protocol.ProgressState.class), outbox.kindsTo(ME).subList(0, 4));
    }

    /**
     * The newest state of the entity of kind {@code kind} in the snapshots {@link #ME} got, or null if the newest
     * snapshot has none.
     */
    private Protocol.EntityState newest(PropDef prop) {
        Protocol.Snapshot last = null;
        for (int to : new int[]{RecordingOutbox.ALL, ME})
            for (var snapshot : outbox.to(to, Protocol.Snapshot.class))
                if (last == null || snapshot.tick > last.tick) last = snapshot;
        assertNotNull(last, "no snapshot");
        for (var e : last.entities) if (SentProps.is(e, prop)) return e;
        return null;
    }

    @Test
    void aLivingTeammateHoldingAGraveForFiveSecondsBringsItsHeroBackThereWithATenthOfItsHealth() {
        var match = game(false, ME, FRIEND);
        var friend = players.get(FRIEND);
        kill(friend);
        for (int i = 0; i < DEATH_TICKS; i++) match.tick(Network.TICK);
        var grave = newest(Props.GRAVE);
        assertNotNull(grave, "the grave stands once the body is gone");
        assertEquals("p" + FRIEND, grave.names);
        match.takeSaveDue();
        int welcomes = outbox.to(FRIEND, Protocol.Welcome.class).size();

        hold(match, ME, grave.id, 4.5f);
        assertTrue(friend.dead(), "not yet");
        hold(match, ME, grave.id, 1);
        assertFalse(friend.dead());
        assertEquals(welcomes + 1, outbox.to(FRIEND, Protocol.Welcome.class).size());
        var health = friend.hero.getComponent(HealthComponent.class).orElseThrow();
        assertEquals(health.max() * 0.1, health.current(), 1e-6);
        var at = friend.hero.getComponent(TransformComponent.class).orElseThrow().pos;
        assertEquals(grave.f, at.x, 0.01f);
        assertEquals(grave.g, at.y, 0.01f);
        assertTrue(match.takeSaveDue(), "a revive is saved");
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) match.tick(Network.TICK);
        assertNull(newest(Props.GRAVE), "the grave is gone");
    }

    @Test
    void aHeroFallenUnderAFloatingBlockIsRevivedThere() {
        var floor = Blocks.stack(Blocks.GRASS);
        var roofed = Blocks.stack(Blocks.GRASS, Blocks.AIR, Blocks.AIR, Blocks.DIRT);
        var level = Level.builder(3, 1).column(0, 0, floor).column(1, 0, roofed).column(2, 0, floor)
            .mark(new Marker(MarkerKind.HERO, 0, 0)).build();
        for (int id : new int[]{ME, FRIEND})
            players.put(id, new Player("pc" + id, "p" + id, HeroSheet.of(HeroStart.basic(HeroClass.values()[0]))));
        var match = new Match(place(level, false), new LevelState(7), PartySize.SOLO, outbox, new SplittableRandom(1), record);
        match.enter(ME, me());
        var friend = players.get(FRIEND);
        match.enter(FRIEND, friend);
        friend.hero.getComponent(TransformComponent.class).orElseThrow().pos.set(1, 0, Level.FLOOR_H);
        kill(friend);
        for (int i = 0; i < DEATH_TICKS; i++) match.tick(Network.TICK);
        var grave = newest(Props.GRAVE);
        assertNotNull(grave);
        assertEquals(Level.FLOOR_H, grave.h, 1e-4f, "on the floor, not on the block over it");

        hold(match, ME, grave.id, 5.5f);
        assertFalse(friend.dead());
        assertEquals(Level.FLOOR_H, friend.hero.getComponent(TransformComponent.class).orElseThrow().pos.z, 1e-4f);
    }

    @Test
    void aGraveGoesWithItsPlayer() {
        var match = game(false, ME, FRIEND);
        kill(players.get(FRIEND));
        for (int i = 0; i < DEATH_TICKS; i++) match.tick(Network.TICK);
        assertNotNull(newest(Props.GRAVE));
        match.leave(FRIEND);
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) match.tick(Network.TICK);
        assertNull(newest(Props.GRAVE));
    }

    @Test
    void aHeroDyingInTheLobbyLeavesNoGrave() {
        var match = game(true, ME);
        kill(me());
        match.tick(Network.TICK);
        assertNull(me().grave);
    }

    /**
     * Seconds left of a cooldown and an effect of 5 s, and mana gained from 0, after a second in a match.
     */
    private double[] afterASecond(boolean lobby) {
        var match = game(lobby, ME);
        var hero = me().hero;
        var cooldowns = hero.getComponent(CooldownsComponent.class).orElseThrow().cooldowns;
        var effects = hero.getComponent(EffectsComponent.class).orElseThrow();
        var mana = hero.getComponent(ManaComponent.class).orElseThrow();
        cooldowns.start("test", 5);
        effects.apply(hero.getComponent(StatsComponent.class).orElseThrow(), Effects.STRENGTH, 5);
        mana.set(0);
        for (int i = 0; i < Network.TICK_RATE; i++) match.tick(Network.TICK);
        return new double[]{cooldowns.left("test"), effects.active().getFirst().remaining(), mana.current()};
    }

    @Test
    void timeStandsStillForHeroesInTheLobbyOnly() {
        assertArrayEquals(new double[]{5, 5, 0}, afterASecond(true));
        var outside = afterASecond(false);
        assertEquals(4, outside[0], 0.1);
        assertEquals(4, outside[1], 0.1);
        assertTrue(outside[2] > 0);
    }

    /**
     * The lobby is in no save and nothing leads back to it, so what lay there would be gone.
     */
    @Test
    void nothingIsDroppedInTheLobby() {
        var match = game(true, ME);
        int cell = storeHelmet();
        outbox.clear();
        match.handle(ME, Asks.drop(me(), cell));
        assertTrue(me().sheet.inventory().get(cell).isPresent());
        assertEquals(List.of(Protocol.Denied.class), outbox.kindsTo(ME));
        assertEquals(Txt.DROP_LOST, outbox.to(ME, Protocol.Denied.class).getFirst().reason);
    }

    /**
     * The player moved another item there and clicked before its client heard that the move was done.
     */
    @Test
    void anItemThePlayerDidNotSeeIsNeitherSoldNorDropped() {
        var match = game(false, ME);
        int cell = storeHelmet();
        var sell = Asks.sell(me(), cell);
        var drop = Asks.drop(me(), cell);
        var inventory = me().sheet.inventory();
        inventory.remove(cell);
        var rare = ItemInstance.plain(TestItems.SPEAR);
        assertTrue(inventory.store(rare));
        assertEquals(rare, inventory.get(cell).orElseThrow());
        int coins = me().sheet.progress().coins();
        outbox.clear();
        match.handle(ME, sell);
        match.handle(ME, drop);
        assertEquals(rare, inventory.get(cell).orElseThrow());
        assertEquals(coins, me().sheet.progress().coins());
        assertTrue(outbox.to(ME).isEmpty());
    }

    @Test
    void eachBodyOfAPlayerHasItsOwnNumber() {
        var match = entered();
        assertEquals(1, outbox.to(ME, Protocol.Welcome.class).getLast().body);
        kill(me());
        for (int i = 0; i < DEATH_TICKS; i++) match.tick(Network.TICK);
        assertEquals(2, outbox.to(ME, Protocol.Welcome.class).getLast().body);
    }
}
