package io.github.asdru22.fridium.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.freeze.FreezingArchRule;
import com.tngtech.archunit.library.freeze.TextFileBasedViolationStore;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Keeps the code's structure from getting worse. What was wrong when a rule was added is listed in its file under
 * {@code src/test/resources/architecture} and tolerated; anything new fails. A run takes what was fixed out of the file:
 * commit that, so it cannot come back. A rule without a file tolerates nothing. What to do when it fails:
 * {@code docs/claude/architecture.md}.
 */
class ArchitectureTest {
    private static JavaClasses game;
    private static ClassLinks links;

    @BeforeAll
    static void readClasses() {
        game = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TEST_FIXTURES)
            .importPackages(ClassLinks.GAME);
        links = new ClassLinks(game);
    }

    @Test
    void packagesUseOnlyLowerLayers() {
        check("layers", Layers.violations(links));
    }

    @Test
    void theServerNeitherDrawsNorPlaysNorReadsInput() {
        check("server-reach", ServerReach.violations(game, links));
    }

    @Test
    void packagesInsideATopPackageFormNoCircle() {
        checkNone(Circles.violations(links));
    }

    @Test
    void sharedHoldsOnlyWhatBothSidesUse() {
        checkNone(Modules.violations(game, links));
    }

    private static void checkNone(Set<String> violations) {
        assertTrue(violations.isEmpty(), () -> String.join("\n", violations));
    }

    /**
     * Fails if {@code violations} holds one that is not in the file {@code baseline}.
     */
    private static void check(String baseline, Set<String> violations) {
        var rule = classes().should(new ArchCondition<JavaClass>("keep to " + baseline) {
            @Override
            public void check(JavaClass type, ConditionEvents events) {
            }

            @Override
            public void finish(ConditionEvents events) {
                violations.forEach(violation -> events.add(SimpleConditionEvent.violated(game, violation)));
            }
        }).as(baseline);
        FreezingArchRule.freeze(rule)
            .persistIn(new TextFileBasedViolationStore(description -> description + ".txt"))
            .check(game);
    }
}
