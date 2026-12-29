package io.github.asdru22.fridium.content.skills;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import io.github.asdru22.fridium.progression.HeroClass;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The rules of {@code docs/skill-tree-design.md}, on every tree that declares archetypes.
 */
class ArchetypeRulesTest {
    /**
     * Heroes whose regions are still being added, so they do not have three archetypes yet. The test fails once one
     * does, so that it leaves this set.
     */
    private static final Set<HeroClass> UNFINISHED = Set.of();

    @TestFactory
    Stream<DynamicTest> treesWithArchetypesFollowTheRules() {
        var trees = new LinkedHashMap<String, SkillTree>();
        trees.put("planned paladin", PlannedPaladin.tree());
        trees.put("planned archer", PlannedArcher.tree());
        Arrays.stream(HeroClass.values()).map(SkillTrees::of).filter(t -> !t.archetypes().isEmpty())
            .forEach(t -> trees.put(t.hero().name(), t));
        return trees.entrySet().stream().map(e -> DynamicTest.dynamicTest(e.getKey(), () -> {
            var rules = new ArchetypeRules(e.getValue(), ArchetypeRules.BUDGET);
            assertEquals(List.of(), rules.shape());
            assertEquals(UNFINISHED.stream().map(HeroClass::name).anyMatch(e.getKey()::equals)
                ? List.of("there must be three archetypes") : List.of(), rules.content());
            assertEquals(List.of(), rules.builds());
        }));
    }

    @Test
    void shapeIsChecked() {
        assertBroken(edit("sturdy-totem", r -> r.at(6, 4)).shape(), "totem-power shares a cell");
        assertBroken(edit("riposte", r -> r.at(0, 5)).shape(), "riposte is above its ability brace");
        assertBroken(edit("dome-rush", r -> r.below("dash")).shape(), "vanguard is entered from the spine 2 times");
        assertBroken(edit("sturdy-totem", r -> r.below("light-step")).shape(), "sturdy-totem hangs below another region's light-step");
        assertBroken(edit("taunt-totem", r -> r.at(7, 4)).shape(), "are not side by side");
    }

    @Test
    void contentIsChecked() {
        assertBroken(edit("fallen-star", r -> r.touching("totem")).content(), "vanguard needs its milestone and final form");
        assertBroken(edit("riposte", r -> r.touching("totem")).below("fallen-star", "riposte").content(),
            "riposte is on the way to fallen-star");
        assertBroken(edit("intercept", r -> r.touching("totem")).content(), "totem has more than two changes");
        assertBroken(edit("intercept", r -> r.touching("totem")).content(), "vanguard needs one change on dash");
        assertBroken(edit("bodyguard", r -> r.below("momentum")).content(), "bodyguard does not come after a change");
    }

    @Test
    void buildsAreChecked() {
        assertBroken(edit("devotion", r -> r.below("judgement")).builds(), "sanctuary cannot be reached without judgement");
    }

    @Test
    void budgetIsChecked() {
        var tight = withBudget(20);
        assertBroken(tight, "fallen-star cannot be reached with all four abilities");
        assertBroken(tight, "vanguard and warden milestones do not fit in one build");
        assertBroken(tight, "execute is in no build that reaches a final form");
        assertBroken(withBudget(60), "vanguard and warden final forms fit in one build");
    }

    private static List<String> withBudget(int budget) {
        return new ArchetypeRules(PlannedPaladin.tree(), budget).builds();
    }

    /**
     * The rules over the planned tree with the node {@code id} changed.
     */
    private static Edited edit(String id, UnaryOperator<PlannedTree.Row> change) {
        return new Edited(only(id, change));
    }

    private static UnaryOperator<PlannedTree.Row> only(String id, UnaryOperator<PlannedTree.Row> change) {
        return row -> row.id().equals(id) ? change.apply(row) : row;
    }

    /**
     * The planned tree with rows changed, built when a rule is asked.
     */
    private record Edited(UnaryOperator<PlannedTree.Row> edit) {
        /**
         * Also hangs {@code id} below {@code parent}, which must be listed before it.
         */
        Edited below(String id, String parent) {
            return new Edited(row -> only(id, r -> r.below(parent)).apply(edit.apply(row)));
        }

        List<String> shape() {
            return rules().shape();
        }

        List<String> content() {
            return rules().content();
        }

        List<String> builds() {
            return rules().builds();
        }

        private ArchetypeRules rules() {
            return new ArchetypeRules(PlannedPaladin.tree(edit), ArchetypeRules.BUDGET);
        }
    }

    private static void assertBroken(List<String> broken, String expected) {
        assertTrue(broken.stream().anyMatch(line -> line.contains(expected)), () -> expected + " not in " + broken);
    }
}
