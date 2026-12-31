package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.ai.ReinforcementsComponent;
import io.github.asdru22.fridium.components.combat.BossComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.combat.RushComponent;
import io.github.asdru22.fridium.components.combat.SlamComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.combat.StunnedComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.level.Pillars;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.Depths;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import io.github.asdru22.fridium.stats.Stat;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Function;
import java.util.stream.IntStream;

/**
 * For tests: a party in a boss's room, in a whole {@link Match}, played by simple rules in place of people. Everyone
 * wears what a lone hero has found by then ({@link FoundGear}), and has no skills.
 */
final class BossFight {
    /**
     * Puts {@code gear} on, by way of the bag, in place of what was worn.
     */
    private static void wear(InventoryComponent inventory, List<ItemInstance> gear) {
        for (var item : gear) {
            int slot = InventoryComponent.slotCell(item.def().type().slots.iterator().next()), cell = inventory.firstFree();
            inventory.remove(slot);
            if (!inventory.store(item) || !inventory.move(cell, slot))
                throw new IllegalStateException("cannot wear " + item.def().id());
        }
    }

    /**
     * How a hero moves against the boss; it attacks whenever it is in range.
     */
    enum Style {
        /**
         * Walks up to it and stays there whatever comes.
         */
        CARELESS,
        /**
         * Steps out of what is announced, behind a pillar when a charge comes, and hits it from behind when it cannot
         * turn.
         */
        CAREFUL
    }

    final RecordingOutbox outbox;
    final Party party;
    final Match match;
    final Level level;
    /**
     * Whether heroes are healed every tick, so that the fight goes on, what they lost counted in {@link #lost}.
     */
    boolean immortal = true;
    /**
     * Health each hero lost, by connection.
     */
    final double[] lost = new double[5];
    private final HeroClass[] heroes;
    int ticks;
    /**
     * Run after every tick of {@link #play}.
     */
    Runnable eachTick = () -> {
    };
    /**
     * For {@link #eachTick} to count in.
     */
    int late;

    /**
     * {@code heroes} in the boss's room of {@code depth} that {@code rooms} builds, connected as 1, 2...
     */
    BossFight(RoomCatalog rooms, int depth, HeroClass... heroes) {
        this(rooms, depth, 1, heroes);
    }

    /**
     * {@code rolls} decides every chance of the fight, such as crits.
     */
    BossFight(RoomCatalog rooms, int depth, long rolls, HeroClass... heroes) {
        this(rooms, depth, rolls, hero -> FoundGear.of(hero, depth, new SplittableRandom(rolls)), heroes);
    }

    /**
     * Every hero wearing what {@code gear} says.
     */
    BossFight(RoomCatalog rooms, int depth, long rolls, Function<HeroClass, List<ItemInstance>> gear, HeroClass... heroes) {
        this.heroes = heroes;
        int[] connections = new int[heroes.length];
        for (int i = 0; i < heroes.length; i++) connections[i] = i + 1;
        outbox = new RecordingOutbox(connections);
        var room = new Room(heroes.length);
        for (int c : connections) {
            if (room.join(c, "pc" + c, "p" + c).isPresent()) throw new IllegalStateException("refused");
            room.pick(c, heroes[c - 1]);
        }
        room.start(1);
        party = Party.fresh(room, null, new MemorySaveStore(), "game", seedWithBossAt(depth), () -> 1000);
        for (int c : connections) {
            party.bind(c);
            wear(party.players().get(c).sheet.inventory(), gear.apply(heroes[c - 1]));
        }
        var id = RoomId.boss(depth);
        match = new Match(Place.room(id, rooms.build(party.request(id), null).level(), party.route(depth)),
            party.levelState(id), new PartySize(heroes.length), outbox, new SplittableRandom(rolls), party.record());
        level = match.level();
        for (int c : connections) match.enter(c, party.players().get(c));
    }

    /**
     * The seed of a game whose first zone ends at {@code depth}.
     */
    static long seedWithBossAt(int depth) {
        for (long seed = 0; seed < 1000; seed++) if (Depths.last(seed) == depth) return seed;
        throw new IllegalArgumentException("No zone ends at " + depth);
    }

    Entity boss() {
        return match.world().first(BossComponent.class).orElse(null);
    }

    static Vector3 pos(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    static HealthComponent health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow();
    }

    Entity hero(int connection) {
        return party.players().get(connection).hero;
    }

    /**
     * Plays on for at most {@code seconds}, all in {@code style}, until the boss or every hero is dead; the seconds of the
     * fight so far, or -1 when the boss still lives.
     */
    float play(Style style, float seconds) {
        for (int i = 0; i < seconds * Network.TICK_RATE; i++) {
            var boss = boss();
            if (boss == null || health(boss).isDead()) return ticks * Network.TICK;
            if (IntStream.rangeClosed(1, heroes.length).allMatch(c -> hero(c) == null || health(hero(c)).isDead())) return -1;
            for (int c = 1; c <= heroes.length; c++) if (hero(c) != null && !health(hero(c)).isDead())
                Asks.input(match, c, input(style, hero(c), boss));
            match.tick(Network.TICK);
            ticks++;
            for (int c = 1; c <= heroes.length; c++) if (hero(c) != null) heal(c);
            eachTick.run();
            outbox.clear();
        }
        return boss() == null || health(boss()).isDead() ? ticks * Network.TICK : -1;
    }

    private void heal(int c) {
        var health = health(hero(c));
        if (!immortal) return;
        lost[c] += health.max() - health.current();
        health.set(health.max());
    }

    private Protocol.Input input(Style style, Entity hero, Entity boss) {
        var at = pos(hero);
        var foe = pos(boss);
        float range = (float) hero.getComponent(StatsComponent.class)
            .orElseThrow().value(Stat.RANGE);
        var to = new Vector2(foe.x - at.x, foe.y - at.y);
        float distance = to.len();
        var move = new Vector2();
        var goal = style == Style.CARELESS ? null : refuge(at, boss, foe);
        if (goal != null) move.set(goal.x - at.x, goal.y - at.y);
        else if (style == Style.CAREFUL && near(hero, at) != null) {
            // Out of reach of whoever is about to strike, still facing the boss.
            var from = near(hero, at);
            move.set(at.x - from.x, at.y - from.y);
        } else if (distance > range * 0.8f) move.set(to);
        if (move.len() < 0.1f) move.setZero();
        around(at, move);
        var input = new Protocol.Input();
        input.moveF = move.x;
        input.moveG = move.y;
        var mark = style == Style.CAREFUL ? nearest(at) : boss;
        var aim = HitboxComponent.middle(mark, pos(mark));
        input.aimF = aim.x;
        input.aimG = aim.y;
        input.aimH = aim.z;
        input.attacks = at.dst(pos(mark)) <= range ? 1 : 0;
        return input;
    }

    /**
     * The living mob nearest to {@code at}: one that was called is dealt with first when it is close.
     */
    private Entity nearest(Vector3 at) {
        Entity[] found = {null};
        match.world().eachEntity(StrikeComponent.class, TransformComponent.class, (mob, strike, t) -> {
            if (!health(mob).isDead() && (found[0] == null || at.dst2(t.pos) < at.dst2(pos(found[0])))) found[0] = mob;
        });
        return found[0];
    }

    /**
     * Where a mob stands that winds up a strike and reaches {@code at}, or null: a hero who shoots keeps out of every
     * strike's reach at all times.
     */
    private Vector3 near(Entity hero, Vector3 at) {
        boolean shoots = hero.hasComponent(RangedAttackComponent.class);
        return match.world().find(StrikeComponent.class, TransformComponent.class, (mob, strike, t) ->
                !health(mob).isDead() && (shoots || strike.windingUp())
                    && at.dst(t.pos) < strike.reach + Hitbox.ACTOR.radius() + (shoots ? 1.2f : 0.4f))
            .map(BossFight::pos).orElse(null);
    }

    /**
     * Where a careful hero at {@code at} goes now; null for up to the boss.
     */
    private Vector2 refuge(Vector3 at, Entity boss, Vector3 foe) {
        var rush = boss.getComponent(RushComponent.class).orElseThrow();
        if (rush.announced()) {
            // Straight out of its lane.
            var side = new Vector2(-rush.dir.y, rush.dir.x);
            float aside = (at.x - foe.x) * side.x + (at.y - foe.y) * side.y;
            return new Vector2(at.x, at.y).mulAdd(side, aside < 0 ? -3 : 3);
        }
        var slam = boss.getComponent(SlamComponent.class).orElseThrow();
        if (slam.announced()) {
            var away = new Vector2(at.x - foe.x, at.y - foe.y);
            if (away.len() > slam.slam.reach().width() + Hitbox.ACTOR.radius() + 0.3f) return new Vector2(at.x, at.y);
            return new Vector2(at.x, at.y).mulAdd(away.nor(), 3);
        }
        // Before a charge: with a pillar between them, unless he has to be found first.
        boolean chasing = boss.getComponent(ChaseAIComponent.class).filter(ai -> ai.chasing).isPresent();
        if (chasing && rush.cooldown < 1.5f) {
            Vector2 best = null;
            for (var pillar : Pillars.standing(level)) {
                var behind = new Vector2(pillar.x - foe.x, pillar.y - foe.y).nor().scl(1.6f).add(pillar.x, pillar.y);
                if (best == null || behind.dst2(at.x, at.y) < best.dst2(at.x, at.y)) best = behind;
            }
            return best;
        }
        return null;
    }

    /**
     * Turns {@code move} aside while a wall is right ahead of {@code at}, and makes it as long as an input's.
     */
    private void around(Vector3 at, Vector2 move) {
        if (move.isZero()) return;
        move.nor();
        for (float turn : new float[]{0, 45, -45, 90, -90, 135, -135}) {
            var dir = new Vector2(move).rotateDeg(turn);
            if (free(at, dir)) {
                move.set(dir);
                return;
            }
        }
    }

    private boolean free(Vector3 at, Vector2 dir) {
        float wide = Hitbox.ACTOR.radius();
        // As wide as its body, or it would stick to corners.
        for (float d = 0.3f; d <= 0.9f; d += 0.3f) for (float side : new float[]{-wide, 0, wide}) {
            int f = Ground.tile(at.x + dir.x * d - dir.y * side), g = Ground.tile(at.y + dir.y * d + dir.x * side);
            if (!level.inside(f, g) || level.closed(f, g) || level.top(f, g) > at.z + 0.6f) return false;
        }
        return true;
    }

    /**
     * Whether the boss lies stunned, which holds it still too, but is the party's chance and no attack.
     */
    boolean stunned() {
        return boss() != null && boss().hasComponent(StunnedComponent.class);
    }

    /**
     * How many of the things that hold the boss still go on now: attacks others see coming, and a stun.
     */
    int attacks() {
        var boss = boss();
        if (boss == null) return 0;
        int going = 0;
        if (boss.getComponent(RushComponent.class).filter(RushComponent::announced).isPresent()) going++;
        if (boss.getComponent(SlamComponent.class).filter(SlamComponent::announced).isPresent()) going++;
        if (boss.getComponent(ReinforcementsComponent.class).filter(call -> call.callLeft > 0).isPresent()) going++;
        if (boss.getComponent(StrikeComponent.class).filter(StrikeComponent::windingUp).isPresent()) going++;
        if (boss.hasComponent(StunnedComponent.class)) going++;
        return going;
    }

    /**
     * Every boss alive, for a room with more than one.
     */
    List<Entity> bosses() {
        var all = new ArrayList<Entity>();
        match.world().eachEntity(BossComponent.class, HealthComponent.class, (e, b, h) -> all.add(e));
        return all;
    }
}
