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

import static org.junit.jupiter.api.Assertions.*;

/**
 * How long the Orc Warlord's fight takes and how deadly he is, played out in a real match by the simple rules of
 * {@link BossFight}. Assumed: second-tier weapon and armor, and no enchantments, artefacts, skills or healing, which all
 * make a party better than here; and no thought for flanks or for each other, which people have.
 * <p>
 * Measured with the numbers he has, 10 careful fights each, at depths 4, 5 and 6:
 * <pre>
 *           won           seconds of those won, on average
 * paladin   10  10  10    162  192  203
 * archer    10   9   7    117  117  139
 * mage       5   3   4    175  168  177
 * rouge      9   5   9    137  155  181
 * all four  10  10  10     50   53   71
 * </pre>
 * A hero who just stands before him dies after 16 to 21 seconds.
 */
class WarlordBalanceTest {
    private static final RoomCatalog ROOMS = RoomCatalog.ofRun(Depths.maps());
    private static final int[] DEPTHS = {4, 5, 6};
    private static final int FIGHTS = 10;

    /**
     * {@link #FIGHTS} careful fights to the death at {@code depth}: some are won, on average in {@code from} to {@code to}
     * seconds.
     */
    private static void winnable(int depth, int from, int to, HeroClass... heroes) {
        int won = 0;
        float seconds = 0;
        for (int i = 0; i < FIGHTS; i++) {
            var fight = new BossFight(ROOMS, depth, i, heroes);
            fight.immortal = false;
            float took = fight.play(BossFight.Style.CAREFUL, 400);
            if (took < 0) continue;
            won++;
            seconds += took;
        }
        var who = Arrays.toString(heroes) + " at depth " + depth;
        assertTrue(won > 0, who + " never wins");
        float average = seconds / won;
        assertTrue(average >= from && average <= to, who + " in " + average + " seconds");
    }

    @Test
    void everyClassCanWinAloneInTwoToThreeMinutesOrSo() {
        for (int depth : DEPTHS) for (var hero : HeroClass.values()) winnable(depth, 90, 220, hero);
    }

    @Test
    void fourCanWinInAMinuteOrSo() {
        for (int depth : DEPTHS) winnable(depth, 45, 120, HeroClass.values());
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
