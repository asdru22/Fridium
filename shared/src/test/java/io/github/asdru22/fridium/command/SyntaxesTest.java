package io.github.asdru22.fridium.command;

import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SyntaxesTest {
    private static Txt refusal(String line) {
        return assertThrows(CommandException.class, () -> Syntaxes.parse(line)).reason();
    }

    @Test
    void readsValuesAndLeavesOutOptionalOnes() throws CommandException {
        var parsed = Syntaxes.parse(" /summon  orc ");
        assertSame(Syntaxes.SUMMON, parsed.syntax());
        assertEquals(new Summonable.Mob(Enemies.ORC), parsed.args().get(Syntaxes.WHO));
        assertEquals(Optional.empty(), parsed.args().find(Syntaxes.COUNT));
        assertEquals(3, Syntaxes.parse("summon orc 3").args().get(Syntaxes.COUNT));
    }

    @Test
    void saysWhatIsWrong() {
        assertEquals(Txt.COMMAND_UNKNOWN, refusal("fly"));
        assertEquals(Txt.COMMAND_UNKNOWN, refusal(""));
        assertEquals(Txt.COMMAND_USAGE, refusal("summon"));
        assertEquals(Txt.COMMAND_USAGE, refusal("summon orc 1 2"));
        assertEquals(Txt.COMMAND_USAGE, refusal("effect"));
        assertEquals(Txt.COMMAND_USAGE, refusal("effect strength"));
        assertEquals(Txt.COMMAND_BAD_VALUE, refusal("summon cow"));
        assertEquals(Txt.COMMAND_BAD_VALUE, refusal("coin add lots"));
        assertEquals(Txt.COMMAND_OUT_OF_RANGE, refusal("coin add -1"));
        assertEquals(Txt.COMMAND_OUT_OF_RANGE, refusal("effect give strength NaN"));
    }

    @Test
    void completesTheLastWord() {
        assertEquals(List.of("summon", "skillpoints", "stats"), Syntaxes.complete("s"));
        assertEquals(List.of("effect"), Syntaxes.complete("ef"));
        assertEquals(List.of("give", "clear"), Syntaxes.complete("effect "));
        assertEquals(List.of("merchant"), Syntaxes.complete("summon mer"));
        assertEquals(List.of("enchanter"), Syntaxes.complete("summon en"));
        assertEquals(List.of("strength"), Syntaxes.complete("effect give str"));
        assertEquals(List.of("add", "set", "remove"), Syntaxes.complete("xp "));
        assertEquals(List.of("kill", "add", "set", "remove"), Syntaxes.complete("health "));
        assertEquals(List.of("max_health", "max_mana"), Syntaxes.complete("stats max"));
        assertEquals(List.of("add", "set", "reset"), Syntaxes.complete("stats damage "));
        assertEquals("/stats <stat> <add|set|reset> [amount]", Syntaxes.usage("stats damage add "));
        assertEquals(List.of(), Syntaxes.complete("xp add "));
        assertEquals("/xp <add|set|remove> <amount>", Syntaxes.usage("xp add "));
    }

    @Test
    void noMobAndNpcShareAName() {
        var options = Syntaxes.WHO.options();
        assertEquals(options.size(), options.stream().distinct().count());
    }

    @Test
    void everyOptionIsOneWord() {
        for (var syntax : Syntaxes.ALL)
            for (var param : syntax.params())
                for (var option : param.options()) assertFalse(option.isEmpty() || option.contains(" "), option);
    }
}
