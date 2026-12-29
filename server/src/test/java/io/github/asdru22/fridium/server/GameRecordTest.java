package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.net.AwardKind;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.progression.HeroClass;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameRecordTest {
    private static final int A = 1, B = 2, C = 3;
    private final GameRecord record = new GameRecord();

    GameRecordTest() {
        record.join(A, "a-pc", "a", HeroClass.PALADIN, 1);
        record.join(B, "b-pc", "b", HeroClass.ARCHER, 2);
        record.join(C, "c-pc", "c", HeroClass.PALADIN, 3);
    }

    private static Protocol.Award award(Protocol.GameSummary summary, AwardKind kind) {
        for (var award : summary.awards) if (award.kind == kind) return award;
        throw new AssertionError("No award " + kind);
    }

    @Test
    void theLeaderOfEachStatWinsItsAward() {
        record.damageDealt(A, 30);
        record.damageDealt(B, 50);
        record.damageDealt(B, 5);
        record.damageTaken(C, 12);
        record.healed(A, 8);
        var summary = record.summary();

        var dealt = award(summary, AwardKind.MOST_DAMAGE_DEALT);
        assertArrayEquals(new int[]{1}, dealt.winners);
        assertEquals(55, dealt.value);
        assertArrayEquals(new int[]{2}, award(summary, AwardKind.MOST_DAMAGE_TAKEN).winners);
        assertArrayEquals(new int[]{0}, award(summary, AwardKind.MOST_HEALING).winners);
        assertEquals(AwardKind.values().length, summary.awards.length);
    }

    @Test
    void aTieNamesEveryLeader() {
        record.death(A);
        record.death(C);
        assertArrayEquals(new int[]{0, 2}, award(record.summary(), AwardKind.MOST_DEATHS).winners);
    }

    @Test
    void nobodyWinsAStatNobodyScored() {
        var summary = record.summary();
        for (var award : summary.awards) assertEquals(0, award.winners.length, award.kind.name());
    }

    @Test
    void aPlayerWithNoEventsHasZeroTotals() {
        record.damageDealt(A, 10);
        var b = record.summary().players[1];
        assertEquals("b", b.name);
        assertEquals(HeroClass.ARCHER, b.hero);
        assertEquals(2, b.level);
        assertEquals(0, b.damageDealt);
        assertEquals(0, b.kills);
        assertEquals(0, b.coins);
        assertEquals(0, b.abilities);
        assertEquals(0, b.manaSpent);
    }

    @Test
    void totalsAddUpAndLevelsFollow() {
        record.kill(A);
        record.kill(A);
        record.coins(A, 5);
        record.coins(A, 7);
        record.xp(A, 40);
        record.level(A, 4);
        var a = record.summary().players[0];
        assertEquals(2, a.kills);
        assertEquals(12, a.coins);
        assertEquals(40, a.xp);
        assertEquals(4, a.level);
    }

    @Test
    void theGameLastsEveryTickGiven() {
        record.tick(5);
        record.tick(2.5f);
        assertEquals(7.5f, record.summary().seconds);
    }

    @Test
    void castsCountAndAddUpTheirMana() {
        record.abilityUsed(B, 20);
        record.abilityUsed(B, 15);
        var b = record.summary().players[1];
        assertEquals(2, b.abilities);
        assertEquals(35, b.manaSpent);
    }

    @Test
    void factsAboutAStrangerAreIgnored() {
        record.damageDealt(99, 10);
        record.kill(99);
        assertEquals(3, record.summary().players.length);
    }
}
