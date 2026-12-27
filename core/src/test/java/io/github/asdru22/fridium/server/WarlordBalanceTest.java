package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.level.Pillars;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.server.route.Depths;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * How long the Orc Warlord's fight takes and how deadly he is, played out in a real match by the simple rules of
 * {@link BossFight}. Assumed: second-tier weapon and armor, and no enchantments, artefacts, skills or healing, which all
 * make a party better than here; and no thought for flanks or for each other, which people have.
 * <p>
 * Measured with the numbers he has, the {@link #FIGHTS} careful fights of these tests each, at depths 4, 5 and 6:
 * <pre>
 *           won of 20     seconds of those won, on average
 * paladin   18  15   8    141  160  170
 * archer    12  10   3    149  163  150
 * mage      14   9   7    144  162  157
 * rouge     18  14   5    133  152  180
 * all four  20  19  20     77   83  108
 * </pre>
 * He is tuned for each class to win 5 to 7 of 10 alone, over the three depths together. 20 fights are too few to tell:
 * over 100 at each depth the paladin won 7.0 of 10, the archer 5.2, the mage 5.5 and the rouge 5.7. A tenth of a tile of
 * his strike's reach, or of a second of its wait, changes the paladin's share by up to 3 of 10, so measure again with many
 * fights after any change. A hero who just stands before him dies after 16 to 21 seconds.
 */
class WarlordBalanceTest {
    private static final RoomCatalog ROOMS = RoomCatalog.ofRun(Depths.maps());
    private static final int[] DEPTHS = {4, 5, 6};
    private static final int FIGHTS = 20;

    /**
     * How many of {@link #FIGHTS} careful fights to the death at {@code depth} are won: some, on average in {@code from}
     * to {@code to} seconds. They are played at the same time, each with its own rolls.
     */
    private static int won(int depth, int from, int to, HeroClass... heroes) {
        var seconds = IntStream.range(0, FIGHTS).parallel().mapToDouble(i -> {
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
     * Between 3.5 and 8.5 of 10, wider than the 5 to 7 he is made for, as so few fights say no better.
     */
    @Test
    void everyClassWinsAboutSixOfTenAloneInTwoToThreeMinutesOrSo() {
        for (var hero : HeroClass.values()) {
            int won = 0;
            for (int depth : DEPTHS) won += won(depth, 75, 220, hero);
            double ofTen = 10.0 * won / (FIGHTS * DEPTHS.length);
            assertTrue(ofTen >= 3.5 && ofTen <= 8.5, hero + " wins " + ofTen + " of 10");
        }
    }

    @Test
    void fourCanWinInAMinuteOrSo() {
        for (int depth : DEPTHS) won(depth, 45, 120, HeroClass.values());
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

    @Test
    void neverTwoAttacksAtOnceAndNeverHeldForLong() {
        for (var style : BossFight.Style.values())
            for (long rolls = 0; rolls < 5; rolls++) {
                var fight = new BossFight(ROOMS, 5, rolls, HeroClass.PALADIN, HeroClass.ARCHER);
                int[] held = {0};
                fight.eachTick = () -> {
                    assertTrue(fight.attacks() <= 1, fight.attacks() + " attacks at once");
                    held[0] = fight.attacks() == 0 ? 0 : held[0] + 1;
                    assertTrue(held[0] < 8 * 60, "held for 8 seconds");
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
