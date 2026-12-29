package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.files.FileHandle;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StatLinesTest {
    @BeforeAll
    static void loadText() {
        Text.load(new FileHandle(new File("../assets/i18n/strings")));
    }

    private static List<Integer> sizes(StatsComponent stats) {
        return StatLines.of(stats).columns().stream().map(List::size).toList();
    }

    private static StatsComponent basic(Stat... stats) {
        var result = new StatsComponent();
        for (var stat : stats) result.with(stat, 1);
        return result;
    }

    @Test
    void eachGroupWithStatsGetsItsOwnColumn() {
        var stats = basic(Stat.MAX_HEALTH, Stat.DAMAGE).with(Stat.ARROW_RAIN_ARROWS, 1).with(Stat.COIN_PICKUP_RANGE, 1);
        assertEquals(List.of(2, 1, 1), sizes(stats));
    }

    @Test
    void pickupRangeDoesNotKeepTheBasicStatsTogether() {
        var stats = basic(Stat.MAX_HEALTH, Stat.DAMAGE, Stat.DEFENSE).with(Stat.COIN_PICKUP_RANGE, 1);
        assertEquals(List.of(2, 1, 1), sizes(stats));
    }

    @Test
    void basicStatsAloneAreSpreadOverTwoOrThreeColumns() {
        assertEquals(List.of(3, 2), sizes(basic(Stat.MAX_HEALTH, Stat.DAMAGE, Stat.DEFENSE, Stat.RANGE, Stat.MAX_MANA)));
        assertEquals(List.of(3, 3, 3), sizes(basic(Stat.MAX_HEALTH, Stat.DAMAGE, Stat.CRIT_CHANCE, Stat.DEFENSE,
            Stat.RANGE, Stat.KNOCKBACK, Stat.ATTACK_SPEED, Stat.MAX_MANA, Stat.MANA_REGEN)));
    }
}
