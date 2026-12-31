package io.github.asdru22.fridium.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.progression.HeroClass;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArchetypeLooksTest {
    @Test
    void everyArchetypeOfAHeroHasATintOfItsOwn() {
        for (var heroClass : HeroClass.values()) {
            var seen = new HashSet<Color>();
            for (var archetype : SkillTrees.of(heroClass).archetypes()) {
                var tint = ArchetypeLooks.tint(archetype);
                assertNotNull(tint, archetype.id());
                assertTrue(seen.add(tint), archetype.id());
            }
        }
    }
}
