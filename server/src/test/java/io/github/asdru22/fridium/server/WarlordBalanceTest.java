package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.level.Pillars;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.Depths;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * How long the Orc Warlord's fight takes and how deadly he is, played out in a real match by the simple rules of
 * {@link BossFight}. Assumed: the gear a lone hero really has by then ({@link FoundGear}), and no enchantments,
 * artefacts, skills or healing, which all make a party better than here; and no thought for flanks or for each other,
 * which people have.
 * <p>
 * Measured with the numbers he has, 300 careful fights at each of depths 4, 5 and 6, with only the weapon raised to his
 * depth:
 * <pre>
 *           won of 10       of all    seconds of those won, on average
 * paladin   6.7  6.1  5.6    6.1      132  133  136
 * archer    7.4  7.1  6.7    7.0      133  136  136
 * mage      5.5  5.5  5.1    5.4      128  130  132
 * rouge     4.9  4.3  3.7    4.3      118  121  122
 * </pre>
 * With the armor raised too, as when the blacksmith was cheap, each class won up to half a fight more of 10, measured
 * before bodies had a size and his strike a wait of 2 seconds.
 * <p>
 * He is meant for each class to win 4 to 7 of 10 alone, over the three depths together. 20 fights are too few to tell. A
 * tenth of a tile of his strike's reach, or of a second of its wait, changes a class's share by up to 3 of 10, so measure
 * again with many fights after any change. When his body became as wide for walls as for blows he ran into his pillars more
 * often, and lay stunned more: 620 health instead of 550 made up for it, as no change of his strike did for all classes.
 * It became 640 when shots began to fly at the middle of his body, with which the archer won 7.2 of 10.
 * The gear counts for as much: a hero without armor wins 0 to 3 of 10.
 */
class WarlordBalanceTest {
    private static final RoomCatalog ROOMS = RoomCatalog.ofRun(Depths.maps());
    private static final int[] DEPTHS = {4, 5, 6};
    /**
     * Fights at each depth: many for one hero alone, whose share of wins is judged.
     */
    private static final int ALONE = 100, TOGETHER = 20;

    /**
     * How many of {@code fights} careful fights to the death at {@code depth} are won: some, on average in {@code from}
     * to {@code to} seconds. They are played at the same time, each with its own rolls.
     */
    private static int won(int fights, int depth, int from, int to, HeroClass... heroes) {
        var seconds = IntStream.range(0, fights).parallel().mapToDouble(i -> {
            var fight = new BossFight(ROOMS, depth, i, heroes);
            fight.immortal = false;
            return fight.play(BossFight.Style.CAREFUL, 400);
        }).filter(took -> took >= 0).toArray();
        var who = Arrays.toString(heroes) + " at depth " + depth;
        assertTrue(seconds.length > 0, who + " never wins");
        double average = Arrays.stream(seconds).average().orElseThrow();
        assertTrue(average >= from && average <= to, who + " in " + average + " seconds");
        return seconds.length;
    }

    /**
     * Between 4 and 7.5 of 10: the 4 to 7 he is made for, and above it what chance makes of {@link #ALONE} fights a depth.
     */
    @Test
    void everyClassWinsAboutHalfAloneInTwoToThreeMinutesOrSo() {
        for (var hero : HeroClass.values()) {
            int won = 0;
            for (int depth : DEPTHS) won += won(ALONE, depth, 90, 180, hero);
            double ofTen = 10.0 * won / (ALONE * DEPTHS.length);
            assertTrue(ofTen >= 4 && ofTen <= 7.5, hero + " wins " + ofTen + " of 10");
        }
    }

    @Test
    void fourCanWinInAMinuteOrSo() {
        for (int depth : DEPTHS) won(TOGETHER, depth, 45, 120, HeroClass.values());
    }

    @Test
    void whoStandsStillInFrontOfHimDiesButNotAtOnce() {
        for (int depth : DEPTHS) for (var hero : HeroClass.values()) {
            var fight = new BossFight(ROOMS, depth, hero);
            fight.immortal = false;
            assertEquals(-1, fight.play(BossFight.Style.CARELESS, 60), "wins careless as " + hero);
            fight = new BossFight(ROOMS, depth, hero);
            fight.immortal = false;
            assertEquals(-1, fight.play(BossFight.Style.CARELESS, 6));
            assertFalse(BossFight.health(fight.hero(1)).isDead(), hero + " dead within 6 seconds at depth " + depth);
        }
    }

    /**
     * Whoever keeps hitting him wins in the end whatever they do: no armor, called orc or fallen pillar makes him one
     * nobody can kill.
     */
    @Test
    void heDiesHoweverCarelessTheFight() {
        for (var hero : HeroClass.values())
            assertTrue(new BossFight(ROOMS, 6, hero).play(BossFight.Style.CARELESS, 400) > 0, "as " + hero);
    }

    /**
     * What he announces follows without a pause for less than 4 seconds (3.4 at most in 240 fights), then heroes can
     * strike back. His stun is not counted: he lies there for 5 seconds, open to every blow, which is the breather itself,
     * and with a strike, a slam and a call right after it he had been held for more than 8.
     */
    @Test
    void neverTwoAttacksAtOnceAndAlwaysABreather() {
        for (var style : BossFight.Style.values())
            for (long rolls = 0; rolls < 5; rolls++) {
                var fight = new BossFight(ROOMS, 5, rolls, HeroClass.PALADIN, HeroClass.ARCHER);
                int[] held = {0}, stunned = {0};
                fight.eachTick = () -> {
                    assertTrue(fight.attacks() <= 1, fight.attacks() + " attacks at once");
                    held[0] = fight.attacks() == 0 || fight.stunned() ? 0 : held[0] + 1;
                    assertTrue(held[0] < 4 * 60, "attacks for 4 seconds on end");
                    stunned[0] = fight.stunned() ? stunned[0] + 1 : 0;
                    assertTrue(stunned[0] <= 5 * 60, "stunned for more than 5 seconds");
                    boolean armored = fight.boss() != null && fight.boss().getComponent(EffectsComponent.class)
                        .orElseThrow().active().stream().anyMatch(a -> a.def == Effects.ARMORED);
                    // The effect follows the tick after a pillar fell.
                    if (armored && Pillars.standing(fight.level).isEmpty()) assertTrue(++fight.late <= 1);
                };
                assertTrue(fight.play(style, 400) > 0);
            }
    }

    @Test
    void theRoomThatIsBuiltWhenNoMapFitsIsAFightTooAndEnds() {
        var plain = RoomCatalog.ofRun(Map.of());
        for (int depth : DEPTHS) {
            var fight = new BossFight(plain, depth, HeroClass.ARCHER);
            assertEquals(4, Pillars.standing(fight.level).size());
            assertTrue(fight.play(BossFight.Style.CAREFUL, 400) > 0);
            assertTrue(Pillars.standing(fight.level).size() < 4, "a charge meets pillars there too");
        }
    }
}
