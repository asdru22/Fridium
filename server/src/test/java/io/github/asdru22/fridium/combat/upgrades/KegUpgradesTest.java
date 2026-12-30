package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HurtingGroundComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.KegArena;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static io.github.asdru22.fridium.systems.ability.KegArena.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * What the skills on Powder Keg do, each learned alone or with Chain Reaction where it needs one.
 */
@ExtendWith(TestItems.class)
class KegUpgradesTest {
    private static final double DAMAGE = 35, MINE_DAMAGE = 21;
    private static final ChainReaction CHAIN = new ChainReaction(1, 0.25);
    private static final BigBang BIG_BANG = new BigBang(3, 2, 0.2, 5);
    private static final Salvage SALVAGE = new Salvage(0.5f, 3);
    private static final String KEG = Abilities.POWDER_KEG.id();

    private final KegArena arena = new KegArena();

    /**
     * Two minefields whose six kegs are all in reach of one another, the first keg being struck.
     */
    private void twoFields() {
        arena.cast(Abilities.MINEFIELD, 11.5f, 10);
        arena.cast(Abilities.MINEFIELD, 12, 10);
        assertEquals(6, arena.kegs().size());
    }

    /**
     * What {@code foe} took from each blast, up to {@code seconds} from now.
     */
    private List<Double> blasts(Entity foe, float seconds) {
        var blasts = new ArrayList<Double>();
        for (float t = 0; t < seconds; t += 1 / 60f) {
            arena.pass(1 / 60f);
            double lost = lost(foe);
            if (lost > 0) blasts.add(lost);
        }
        return blasts;
    }

    private static void assertBlasts(List<Double> expected, List<Double> blasts) {
        assertEquals(expected.size(), blasts.size(), blasts.toString());
        for (int i = 0; i < expected.size(); i++) assertEquals(expected.get(i), blasts.get(i), 1e-3, "blast " + i);
    }

    private void strike(Vector3 keg) {
        arena.arrow(arena.archer, keg.x - 0.4f, keg.y);
    }

    @Test
    void withoutChainReactionAKegLeavesTheOthersAlone() {
        arena.cast(Abilities.MINEFIELD, 12, 10);
        arena.shoot(arena.kegs().getFirst());
        arena.pass(1);
        assertEquals(2, arena.kegs().size());
    }

    @Test
    void kegsOutOfReachOfTheBlastStay() {
        arena.learn(CHAIN);
        arena.cast(Abilities.MINEFIELD, 12, 10);
        var foe = arena.foe(12, 10);
        strike(arena.kegs().getFirst());
        // The kegs of one field are 2.6 tiles apart and a blast reaches 2. Whoever has Chain Reaction has Big Barrel too.
        assertBlasts(List.of(MINE_DAMAGE), blasts(foe, 1));
        assertEquals(2, arena.kegs().size());
    }

    @Test
    void bothFieldsGoOffInOneChain() {
        stats(arena.archer).with(Stat.KEG_REACH, 0.75);
        arena.learn(CHAIN);
        twoFields();
        var foe = arena.foe(11.8f, 10);
        strike(arena.kegs().getFirst());
        assertBlasts(List.of(21.0, 21 * 1.25, 21 * 1.5, 21 * 1.75, 21 * 2.0, 21 * 2.25), blasts(foe, 1.2f));
        assertEquals(0, arena.kegs().size());
    }

    @Test
    void theNearestGoesOffFirst() {
        arena.learn(CHAIN);
        arena.cast(Abilities.POWDER_KEG, 10, 10.5f);
        arena.cast(Abilities.MINEFIELD, 11, 10);
        // From the plain one, which reaches 3 tiles.
        var plain = arena.kegs().stream().filter(k -> k.y == 10.5f).findFirst().orElseThrow();
        var others = new ArrayList<>(arena.kegs());
        others.remove(plain);
        others.sort((a, b) -> Float.compare(a.dst(plain), b.dst(plain)));
        arena.shoot(plain);
        assertEquals(others.size(), arena.kegs().size());
        while (!others.isEmpty()) {
            arena.pass(0.15f);
            others.removeFirst();
            assertEquals(Set.copyOf(others), Set.copyOf(arena.kegs()));
        }
    }

    @Test
    void twoSetsStandAndAThirdTakesThePlaceOfTheOldest() {
        arena.learn(CHAIN);
        arena.cast(Abilities.POWDER_KEG, 8, 10);
        arena.pass(0.1f);
        arena.cast(Abilities.POWDER_KEG, 12, 10);
        arena.pass(0.1f);
        assertEquals(2, arena.kegs().size());
        arena.cast(Abilities.POWDER_KEG, 10, 12);
        assertEquals(2, arena.kegs().size());
        assertTrue(arena.kegs().stream().noneMatch(k -> k.x < 9));
    }

    @Test
    void bigBangIsTheLastOfAtLeastThree() {
        stats(arena.archer).with(Stat.KEG_REACH, 0.75);
        arena.learn(CHAIN, BIG_BANG);
        arena.cast(Abilities.MINEFIELD, 12, 10);
        var foe = arena.foe(12, 10);
        // 5 tiles from the last one: only a blast twice as wide gets there.
        var far = arena.foe(11.25f, 3.7f);
        strike(arena.kegs().getFirst());
        assertBlasts(List.of(21.0, 21 * 1.25, 21 * 1.5 * 1.4), blasts(foe, 1));
        assertEquals(21 * 1.5 * 1.4, lost(far), 1e-3);
    }

    @Test
    void twoKegsAreNoBigBang() {
        arena.learn(CHAIN, BIG_BANG);
        arena.cast(Abilities.POWDER_KEG, 11, 10);
        arena.cast(Abilities.POWDER_KEG, 13, 10);
        var foe = arena.foe(12, 11);
        strike(arena.kegs().getFirst());
        assertBlasts(List.of(DAMAGE, DAMAGE * 1.25), blasts(foe, 1));
    }

    private void coolDown() {
        arena.archer.getOrAdd(CooldownsComponent.class, CooldownsComponent::new).cooldowns.start(KEG, 8);
    }

    private float cooldown() {
        return arena.archer.getComponent(CooldownsComponent.class).orElseThrow().cooldowns.left(KEG);
    }

    private void weakFoes(int count) {
        for (int i = 0; i < count; i++) {
            var foe = arena.foe(12, 11);
            foe.getComponent(HealthComponent.class).orElseThrow().set(5);
        }
    }

    @Test
    void salvageTakesTimeOffForEachKill() {
        arena.learn(SALVAGE);
        coolDown();
        arena.cast(Abilities.POWDER_KEG, 12, 10);
        weakFoes(3);
        arena.foe(12, 11);
        arena.shoot(arena.kegs().getFirst());
        assertEquals(8 - 1.5f, cooldown(), 1e-3);
    }

    @Test
    void salvageStopsAtItsMostForEachCast() {
        arena.learn(SALVAGE);
        for (int cast = 0; cast < 2; cast++) {
            coolDown();
            arena.cast(Abilities.POWDER_KEG, 12, 10);
            weakFoes(9);
            arena.shoot(arena.kegs().getFirst());
            assertEquals(8 - 3f, cooldown(), 1e-3);
        }
    }

    @Test
    void scorchedEarthBurnsAndDoesNotAddUp() {
        arena.learn(new ScorchedEarth(4, 0.5f, 3));
        arena.cast(Abilities.MINEFIELD, 12, 10);
        for (var keg : arena.kegs()) arena.arrow(arena.archer, keg.x - 0.2f, keg.y);
        arena.pass(0.05f);
        var foe = arena.foe(12, 10);
        assertBlasts(List.of(4.0, 4.0, 4.0, 4.0), blasts(foe, 1.6f));
        arena.pass(1.5f);
        assertTrue(arena.world.first(HurtingGroundComponent.class).isEmpty());
        lost(foe);
        arena.pass(1);
        assertEquals(0, lost(foe));
    }

    @Test
    void nailBombThrowsArrowsThatSetNothingOff() {
        arena.learn(new NailBomb(8, 6), new ChainReaction(1, 0.25));
        arena.cast(Abilities.POWDER_KEG, 13, 10);
        // 3.5 tiles further: out of reach of the blast, in the way of the arrow that flies back along f.
        arena.cast(Abilities.POWDER_KEG, 9.5f, 10);
        var hit = arena.foe(17, 10);
        var keg = arena.kegs().stream().filter(k -> k.x > 12).findFirst().orElseThrow();
        arena.shoot(keg);
        var arrows = new ArrayList<ProjectileComponent>();
        arena.world.each(ProjectileComponent.class, arrows::add);
        assertEquals(8, arrows.size());
        arena.pass(1);
        assertEquals(6, lost(hit), 1e-3);
        assertEquals(1, arena.kegs().size());
    }

    /**
     * What a foe beside a keg takes that the archer strikes from {@code distance} tiles away.
     */
    private double shotFrom(float distance) {
        arena.cast(Abilities.POWDER_KEG, 12, 10);
        var foe = arena.foe(12, 11);
        pos(arena.archer).x = 12 - distance;
        arena.shoot(arena.kegs().getFirst());
        pos(arena.archer).x = 10;
        arena.world.despawn(foe);
        return lost(foe);
    }

    @Test
    void longShotIsForKegsFarAway() {
        arena.learn(new LongShot(5, 0.4));
        assertEquals(DAMAGE, shotFrom(4.9f), 1e-3);
        assertEquals(DAMAGE * 1.4, shotFrom(5.1f), 1e-3);
    }

    @Test
    void longShotIsNotForSteps() {
        arena.learn(new LongShot(5, 0.4));
        arena.cast(Abilities.MINEFIELD, 12, 10);
        pos(arena.archer).x = 2;
        var foe = arena.foe(13.5f, 10);
        arena.pass(1);
        assertEquals(MINE_DAMAGE, lost(foe), 1e-3);
    }
}
