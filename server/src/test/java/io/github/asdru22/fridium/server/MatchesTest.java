package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.level.PlacedComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.progression.XpDropComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.progression.MobGrowth;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.net.SentProps;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.BuiltRoom;
import io.github.asdru22.fridium.server.route.Content;
import io.github.asdru22.fridium.server.route.GeneratedRooms;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.server.route.RoomRequest;
import io.github.asdru22.fridium.server.route.RoomSource;
import io.github.asdru22.fridium.server.save.GameSave.SavedRoomId;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class MatchesTest {
    private static final int ANN = 1, BOB = 2;
    private static final String START = "start";
    private static final RoomId FIRST = RoomId.spine(1);
    /**
     * Ticks a dying hero takes at most before it is despawned; far more than the death animation.
     */
    private static final int DEATH_TICKS = 10 * Network.TICK_RATE;
    /**
     * Floor tiles between a room's own layout and what {@link #fitting} adds to it: out of reach of a door's gathering
     * and of the mobs' sight.
     */
    private static final int FAR = 16;
    private final RecordingOutbox outbox = new RecordingOutbox(ANN, BOB);
    private final Room room = new Room(2);
    private final Party party = Party.fresh(room, null, null, "game", 7, () -> 0);

    /**
     * A started game of Ann, the host, and Bob, both on a first level with id {@code firstMap} whose door, right of the
     * hero spawn, leads into the run, to {@link #FIRST}, whose main exit is right of the hero spawn too; every other
     * room is a small one, its doors {@link #fitting} added.
     * The first level runs on to the right, far enough to be out of
     * {@link io.github.asdru22.fridium.entities.Door#GATHER}.
     */
    private Matches started(String firstMap) {
        return started(firstMap, fitted(id -> id.depth() == 1 && id.spine() ? "#PD......#" : "#.P.#"));
    }

    /**
     * As {@link #started(String)}, but each room built by {@code rooms}.
     */
    private Matches started(String firstMap, RoomCatalog rooms) {
        room.join(ANN, "ann-pc", "Ann");
        room.join(BOB, "bob-pc", "Bob");
        room.pick(ANN, HeroClass.PALADIN);
        room.pick(BOB, HeroClass.ARCHER);
        assertTrue(room.start(ANN));
        party.bind(ANN);
        party.bind(BOB);
        return began(party, firstMap, rooms);
    }

    /**
     * The game of {@code party}, whose players are seated, started on a first level as {@link #started(String)}'s.
     */
    private Matches began(Party party, String firstMap, RoomCatalog rooms) {
        var matches = new Matches(outbox, party, Level.parse("##########", "#PD......#", "##########"), firstMap,
            rooms, new SplittableRandom(1));
        matches.start();
        matches.tick(Network.TICK);
        return matches;
    }

    /**
     * Rooms from {@code sources}, asked in order.
     */
    private static RoomCatalog catalog(RoomSource... sources) {
        return new RoomCatalog(List.of(sources));
    }

    /**
     * Rooms each laid out on one row of floor between walls as {@code rows} gives it for the room, made to fit the
     * room ({@link #fitting}), pinned {@code test}.
     */
    private static RoomCatalog fitted(Function<RoomId, String> rows) {
        return catalog(fittedSource(rows, "test"));
    }

    private static RoomSource fittedSource(Function<RoomId, String> rows, String pin) {
        return request -> Optional.of(new BuiltRoom(fitting(request, rows.apply(request.room())), pin));
    }

    /**
     * The room laid out as {@code row}, between walls, made to fit {@code request}: its doors go to the exits that open
     * in order (main, then each branch; back, then on), and the doors, orc and chest the room still lacks are added
     * {@link #FAR} tiles to the right, the NPCs it holds on the first free tiles; an orc the room should not hold is taken out.
     */
    private static Level fitting(RoomRequest request, String row) {
        boolean fight = request.contents().has(Content.FIGHT), loot = request.contents().has(Content.LOOT);
        if (!fight) row = row.replace('O', '.');
        var extra = new StringBuilder();
        long doors = request.exits().stream().filter(e -> e.way().opens).count() - row.chars().filter(c -> c == 'D').count();
        for (long i = 0; i < doors; i++) extra.append("D.");
        if (fight && row.indexOf('O') < 0) extra.append('O');
        if (loot) extra.append('C');
        if (!extra.isEmpty()) extra.insert(0, ".".repeat(FAR));
        var middle = row.substring(0, row.length() - 1) + extra + "#";
        var wall = "#".repeat(middle.length());
        var level = Level.parse(wall, middle, wall);
        if (request.contents().has(Content.MERCHANT)) level = withNpc(level, Npcs.MERCHANT);
        if (request.contents().has(Content.BLACKSMITH)) level = withNpc(level, Npcs.BLACKSMITH);
        if (request.contents().has(Content.DRUID)) level = withNpc(level, Npcs.DRUID);
        return request.contents().has(Content.ENCHANTER) ? withNpc(level, Npcs.ENCHANTER) : level;
    }

    /**
     * {@code level}, floor on row 1 alone, with {@code npc} on its first free tile.
     */
    static Level withNpc(Level level, NpcDef npc) {
        var b = Level.builder(level.width(), level.height());
        for (int f = 0; f < level.width(); f++) for (int g = 0; g < level.height(); g++) b.column(f, g, level.column(f, g));
        level.pools().forEach(b::pool);
        level.placed().forEach(b::put);
        int f = 1;
        while (taken(level, f)) f++;
        return b.place(new PlacedProp(Props.NPC, f, 1, npc.id())).build();
    }

    private static boolean taken(Level level, int f) {
        return level.placed().stream().anyMatch(placed -> placed.f() == f);
    }

    private Player player(int connection) {
        return party.players().get(connection);
    }

    /**
     * The entities in the newest snapshot {@code connection} got.
     */
    private List<Protocol.EntityState> seenBy(int connection) {
        var snapshots = outbox.to(connection, Protocol.Snapshot.class);
        assertFalse(snapshots.isEmpty(), "no snapshot for " + connection);
        return Arrays.asList(snapshots.getLast().entities);
    }

    private int doorSeenBy(int connection) {
        return seenBy(connection).stream().filter(e -> SentProps.is(e, Props.DOOR)).findFirst().orElseThrow().id;
    }

    private long heroesSeenBy(int connection) {
        return seenBy(connection).stream().filter(e -> e.kind == NetKind.HERO).count();
    }

    /**
     * {@code connection}'s player holds the button on the door it sees for 1.5 s.
     */
    private void holdDoor(Matches matches, int connection) {
        var input = new Protocol.Input();
        input.held = doorSeenBy(connection);
        Asks.input(matches, connection, input);
        for (int i = 0; i < Network.TICK_RATE * 3 / 2; i++) matches.tick(Network.TICK);
    }

    /**
     * {@code connection}'s player, and every other living hero of the party, stand next to the door at column
     * {@code f}, then it holds the button on that door for up to 1.5 s, until the party moved: the room it arrives in
     * is not ticked yet.
     */
    private void holdDoorAt(Matches matches, int connection, int f) {
        for (int c : new int[]{ANN, BOB}) if (player(c) != null && player(c).hero != null) standAt(c, f == 1 ? 2 : f - 1);
        tickSnapshots(matches);
        var input = new Protocol.Input();
        input.held = seenBy(connection).stream().filter(e -> SentProps.is(e, Props.DOOR) && Math.round(e.f) == f)
            .findFirst().orElseThrow().id;
        Asks.input(matches, connection, input);
        var from = matches.match();
        for (int i = 0; i < Network.TICK_RATE * 3 / 2 && matches.match() == from; i++) matches.tick(Network.TICK);
    }

    /**
     * Rooms where the party can walk out and back: each spine room has its main exit at column 1, left of the hero
     * spawn, the door into branch 1 at column 3, right of it, and an orc far off at column 14; each branch room has
     * the way back at column 2.
     */
    private Matches withBranch() {
        return started(START, fitted(id -> id.spine() ? "#DPD..........O#" : "#PD..#"));
    }

    /**
     * The one mob of the party's match.
     */
    private static Entity mob(Matches matches) {
        return matches.match().world().first(XpDropComponent.class).orElseThrow();
    }

    /**
     * Kills every mob of the map in the party's room, as a fight shuts doors until then ({@link LockedDoorsTest}).
     */
    private static void clear(Matches matches) {
        matches.match().world().each(PlacedComponent.class, HealthComponent.class,
            (mob, health) -> health.hurt(Double.MAX_VALUE));
        matches.tick(Network.TICK);
    }

    private void tickSnapshots(Matches matches) {
        outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) matches.tick(Network.TICK);
    }

    private static void kill(Player player) {
        player.hero.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
    }

    private void standAt(int connection, float f) {
        player(connection).hero.getComponent(TransformComponent.class).orElseThrow().pos.x = f;
    }

    @Test
    void aDoorOpensOnlyWithThePartyGatheredAndTakesEveryone() {
        var matches = started(START);
        standAt(BOB, 8);
        holdDoor(matches, ANN);
        assertNull(matches.match().room(), "Bob is too far");
        var denied = outbox.to(ANN, Protocol.Denied.class);
        assertEquals(1, denied.size());
        assertEquals(Txt.DOOR_GATHER, denied.getFirst().reason);

        standAt(BOB, 3);
        holdDoor(matches, ANN);
        assertEquals(FIRST, matches.match().room());
        assertTrue(matches.match().has(ANN) && matches.match().has(BOB));
        assertEquals(FIRST, party.entry(), "the party's last room");
        tickSnapshots(matches);
        assertEquals(2, heroesSeenBy(ANN));
    }

    @Test
    void theDeadNeitherHoldTheDoorNorStayBehindAndTheGameEndsWithNobodyAlive() {
        var matches = started(START);
        outbox.clear();
        kill(player(BOB));
        for (int i = 0; i < DEATH_TICKS; i++) matches.tick(Network.TICK);
        assertFalse(matches.over(), "Ann lives");
        holdDoor(matches, ANN);
        assertEquals(FIRST, matches.match().room());
        assertTrue(matches.match().has(BOB), "Bob watches Ann on the new level");
        assertFalse(outbox.to(BOB, Protocol.LevelData.class).isEmpty(), "Bob gets the level he watches");
        assertTrue(outbox.to(BOB, Protocol.Welcome.class).isEmpty(), "but no hero in it");

        kill(player(ANN));
        for (int i = 0; i < DEATH_TICKS && !matches.over(); i++) matches.tick(Network.TICK);
        assertTrue(matches.over());
        assertEquals(1, outbox.to(RecordingOutbox.ALL, Protocol.GameSummary.class).size());
        outbox.clear();
        matches.tick(Network.TICK);
        assertTrue(outbox.to(ANN).isEmpty() && outbox.to(BOB).isEmpty(), "nothing more once over");
    }

    @Test
    void theDeadComeBackWithAThirdOfTheirHealthThroughAMainExitOnly() {
        var matches = started(START);
        holdDoor(matches, ANN);
        kill(player(BOB));
        for (int i = 0; i < DEATH_TICKS; i++) matches.tick(Network.TICK);
        assertTrue(player(BOB).dead());
        clear(matches);
        holdDoorAt(matches, ANN, 2);
        assertEquals(RoomId.spine(2), matches.match().room());
        assertFalse(player(BOB).dead());
        var health = player(BOB).hero.getComponent(HealthComponent.class).orElseThrow();
        assertEquals(health.max() * 0.3, health.current(), 1e-6);
        assertNull(player(BOB).grave);
    }

    @Test
    void aDoorClosesTheMerchantsWindowForGood() {
        var matches = withBranch();
        holdDoor(matches, ANN);
        clear(matches);
        holdDoorAt(matches, ANN, 1);
        assertEquals(RoomId.spine(2), matches.match().room(), "a big area, with a merchant");
        clear(matches);
        standAt(ANN, 4);
        tickSnapshots(matches);
        var click = new Protocol.Interact();
        click.id = seenBy(ANN).stream().filter(e -> SentProps.is(e, Props.NPC)).findFirst().orElseThrow().id;
        matches.handle(ANN, click);
        matches.tick(Network.TICK);
        assertEquals(click.id, outbox.to(ANN, Protocol.NpcVisit.class).getLast().npc);
        assertEquals(5, outbox.to(ANN, Protocol.StockState.class).getLast().items.length, "for a party of two");

        player(ANN).sheet.setCoins(1_000_000);
        holdDoorAt(matches, ANN, 3);
        assertEquals(new RoomId(2, 1, 1), matches.match().room());
        outbox.clear();
        var buy = new Protocol.BuyItem();
        buy.npc = click.id;
        matches.handle(ANN, buy);
        matches.handle(ANN, new Protocol.LeaveNpc());
        matches.tick(Network.TICK);
        assertEquals(1_000_000, player(ANN).sheet.progress().coins());
        clear(matches);
        holdDoorAt(matches, ANN, 2);
        assertEquals(RoomId.spine(2), matches.match().room());
        matches.handle(ANN, buy);
        matches.tick(Network.TICK);
        assertEquals(1_000_000, player(ANN).sheet.progress().coins(), "back beside the merchant, its window is shut");
        assertTrue(outbox.to(ANN, Protocol.NpcVisit.class).isEmpty());
    }

    @Test
    void anAwayDeadHeroComesBackOnceItsDepthIsForgotten() {
        var matches = started(START);
        holdDoor(matches, ANN);
        kill(player(BOB));
        for (int i = 0; i < DEATH_TICKS; i++) matches.tick(Network.TICK);
        party.leave(BOB);
        matches.leave(BOB);
        clear(matches);
        holdDoorAt(matches, ANN, 2);
        assertEquals(RoomId.spine(2), matches.match().room());

        party.bind(BOB);
        matches.enter(BOB);
        assertFalse(player(BOB).dead());
        var health = player(BOB).hero.getComponent(HealthComponent.class).orElseThrow();
        assertEquals(health.max() * 0.3, health.current(), 1e-6);
    }

    @Test
    void anyoneOpensTheLobbyDoorWithThePartyThereAndItLeadsWhereThePartyGot() {
        var matches = started(MapFiles.LOBBY);
        holdDoor(matches, BOB);
        assertEquals(FIRST, matches.match().room());
        assertTrue(matches.match().has(ANN) && matches.match().has(BOB));
    }

    @Test
    void aPlayerComingBackJoinsTheParty() {
        var matches = started(MapFiles.LOBBY);
        holdDoor(matches, ANN);
        party.leave(BOB);
        matches.leave(BOB);
        party.bind(BOB);
        matches.enter(BOB);
        assertEquals(FIRST, matches.match().room());
        assertTrue(matches.match().has(BOB));
    }

    /**
     * How many times its own health the mob of the party's room has.
     */
    private static double toughness(Matches matches) {
        return mob(matches).getComponent(HealthComponent.class).orElseThrow().max()
            / Enemies.ORC.stats().newStats().value(Stat.MAX_HEALTH);
    }

    @Test
    void mobsAreAsToughAsThePartyThatLeftTheLobbyIsLarge() {
        var matches = withBranch();
        holdDoor(matches, ANN);
        assertEquals(1.2, toughness(matches), 1e-9);
    }

    @Test
    void theDeadCountForHowToughMobsAre() {
        var matches = withBranch();
        kill(player(BOB));
        for (int i = 0; i < DEATH_TICKS; i++) matches.tick(Network.TICK);
        holdDoor(matches, ANN);
        assertEquals(1.2, toughness(matches), 1e-9);
    }

    @Test
    void whoLeftBeforeThePartyLeftTheLobbyDoesNotCount() {
        var matches = withBranch();
        party.leave(BOB);
        matches.leave(BOB);
        holdDoor(matches, ANN);
        assertEquals(1, toughness(matches), 1e-9);
    }

    @Test
    void whoLeavesLaterStillCountsInTheRoomsAhead() {
        var matches = withBranch();
        holdDoor(matches, ANN);
        party.leave(BOB);
        matches.leave(BOB);
        clear(matches);
        holdDoorAt(matches, ANN, 1);
        assertEquals(RoomId.spine(2), matches.match().room());
        // The room's depth makes it tougher too.
        assertEquals(1.2 * MobGrowth.atDepth(2).health(), toughness(matches), 1e-9);
    }

    @Test
    void aRoomStaysAsThePartyLeftItUntilAMainExit() {
        var matches = withBranch();
        holdDoor(matches, ANN);
        assertEquals(FIRST, matches.match().room());
        var spine = matches.match();
        var orc = mob(matches);
        var health = orc.getComponent(HealthComponent.class).orElseThrow();
        health.hurt(health.max() / 2);
        holdDoorAt(matches, ANN, 3);
        var branch = new RoomId(1, 1, 1);
        assertEquals(branch, matches.match().room());
        assertTrue(spine.isEmpty(), "nobody stays behind");
        assertFalse(spine.world().contains(player(ANN).hero), "nor any hero's body");
        var left = orc.getComponent(TransformComponent.class).orElseThrow().pos.cpy();
        double hurt = health.current();

        clear(matches);
        holdDoorAt(matches, ANN, 2);
        assertSame(spine, matches.match(), "the room the party left");
        assertSame(orc, mob(matches), "the same orc");
        assertEquals(left, orc.getComponent(TransformComponent.class).orElseThrow().pos, "where it stood");
        assertEquals(hurt, health.current(), 1e-9, "as hurt as it was");
        assertTrue(health.current() < health.max());
        var mobs = new int[1];
        spine.world().each(XpDropComponent.class, xp -> mobs[0]++);
        assertEquals(1, mobs[0], "nothing spawned again");
        assertTrue(matches.keeps(branch));

        clear(matches);
        holdDoorAt(matches, ANN, 1);
        assertEquals(RoomId.spine(2), matches.match().room());
        assertFalse(matches.keeps(FIRST) || matches.keeps(branch), "the depth left behind is forgotten");
        assertTrue(matches.keeps(RoomId.spine(2)));
    }

    @Test
    void lootForOnePlayerStaysItsOwnInAKeptRoomAndAcrossARejoin() {
        var matches = withBranch();
        holdDoor(matches, ANN);
        var spine = matches.match();
        Item.spawnFor(spine.world(), ItemInstance.plain(PaladinWeapons.DULL_SWORD), 10, 1, Level.FLOOR_H,
            player(BOB).uid, spine.ids());
        holdDoorAt(matches, ANN, 3);
        clear(matches);
        holdDoorAt(matches, ANN, 2);
        assertSame(spine, matches.match());
        tickSnapshots(matches);
        assertEquals(1, seenBy(BOB).stream().filter(e -> e.kind == NetKind.ITEM).count(), "Bob's loot waited for him");
        assertEquals(0, seenBy(ANN).stream().filter(e -> e.kind == NetKind.ITEM).count());

        // Bob comes back on a new connection: the loot is his by his id, not his old connection.
        int again = 3;
        party.leave(BOB);
        matches.leave(BOB);
        room.leave(BOB);
        room.join(again, "bob-pc", "Bob");
        party.bind(again);
        matches.enter(again);
        tickSnapshots(matches);
        assertEquals(1, seenBy(again).stream().filter(e -> e.kind == NetKind.ITEM).count());
        assertEquals(0, seenBy(ANN).stream().filter(e -> e.kind == NetKind.ITEM).count());
    }

    @Test
    void everyRoomOfTheDepthIsSavedWhole() {
        var matches = withBranch();
        holdDoor(matches, ANN);
        var health = mob(matches).getComponent(HealthComponent.class).orElseThrow();
        health.hurt(health.max() / 2);
        double share = health.current() / health.max();
        holdDoorAt(matches, ANN, 3);
        matches.capture();
        var saved = Arrays.stream(party.toSave().rooms).filter(r -> SavedRoomId.toRoom(r.room).equals(FIRST)).findFirst()
            .orElseThrow();
        assertNotNull(saved.contents, "the room the party left, not only its own");
        assertEquals(1, saved.contents.mobs.length);
        assertEquals(share, saved.contents.mobs[0].health, 1e-9);
        assertTrue(Arrays.stream(party.toSave().rooms).allMatch(r -> r.contents != null), "every room entered");
    }

    @Test
    void theGameGoesOnWithNobodyConnectedAndTheirLevelWaits() {
        var matches = started(START);
        holdDoor(matches, ANN);
        for (int connection : new int[]{ANN, BOB}) {
            party.leave(connection);
            matches.leave(connection);
        }
        for (int i = 0; i < DEATH_TICKS; i++) matches.tick(Network.TICK);
        assertFalse(matches.over(), "nobody died");
        party.bind(BOB);
        matches.enter(BOB);
        assertEquals(FIRST, matches.match().room());
        assertTrue(matches.match().has(BOB));
    }

    @Test
    void aHandMadeRoomWithTooFewDoorsFallsThroughToAGeneratedOne() {
        var tooFew = Level.parse("#####", "#PD.#", "#####");
        var matches = started(START, catalog(request -> Optional.of(new BuiltRoom(tooFew, "map:few#1")),
            new GeneratedRooms()));
        holdDoor(matches, ANN);
        assertEquals(FIRST, matches.match().room(), "the run goes on");
        assertEquals(GeneratedRooms.PIN, party.pin(FIRST));
    }

    @Test
    void aSavedRoomKeepsWhatWasDoneThereOnlyWhileItsLevelIsBuiltTheSame() {
        var matches = started(START, catalog(fittedSource(id -> "#.P.#", "map:first#1")));
        holdDoor(matches, ANN);
        matches.capture();
        var save = party.toSave();
        assertEquals("map:first#1", Arrays.stream(save.rooms).filter(r -> SavedRoomId.toRoom(r.room).equals(FIRST))
            .findFirst().orElseThrow().source);

        var same = reloaded(save, catalog(fittedSource(id -> "#.P.#", "map:first#1")));
        assertTrue(same.levelState(FIRST).contents().isPresent(), "the same level: the room as it was");

        var changed = reloaded(save, catalog(fittedSource(id -> "#..P..#", "map:first#2")));
        assertTrue(changed.levelState(FIRST).contents().isEmpty(), "another level: what was kept of it is dropped");
        assertEquals("map:first#2", changed.pin(FIRST));
    }

    /**
     * {@code save} reloaded with Ann alone, whose party walks through the first level's door, back into the room it
     * last reached, built by {@code rooms}.
     */
    private Party reloaded(GameSave save, RoomCatalog rooms) {
        var seats = new Room(2);
        var restored = Party.restore(seats, null, save, () -> 0);
        seats.join(ANN, "ann-pc", "Ann");
        assertTrue(seats.start(ANN));
        restored.bind(ANN);
        var matches = began(restored, START, rooms);
        holdDoor(matches, ANN);
        assertEquals(FIRST, matches.match().room());
        return restored;
    }

    /**
     * A client goes on sending inputs of the last level until it hears of the new one.
     */
    @Test
    void inputsForTheLevelLeftDoNotMoveTheHeroInTheNext() {
        var matches = started(START);
        var late = new Protocol.Input();
        late.body = outbox.to(BOB, Protocol.Welcome.class).getLast().body;
        late.seq = 5000;
        late.moveF = 1;
        late.attacks = 1;
        holdDoor(matches, ANN);
        assertEquals(FIRST, matches.match().room());
        var pos = player(BOB).hero.getComponent(TransformComponent.class).orElseThrow().pos;
        float before = pos.x;
        matches.handle(BOB, late);
        tickSnapshots(matches);
        assertEquals(before, pos.x, 1e-3);
        assertTrue(seenBy(BOB).stream().allMatch(e -> e.inputSeq == 0), "it answers no input of the last screen");

        Asks.input(matches, BOB, late);
        tickSnapshots(matches);
        assertTrue(pos.x > before);
    }
}
