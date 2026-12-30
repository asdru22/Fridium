package io.github.asdru22.fridium.content;

import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.progression.HeroClass;

import java.util.ArrayList;
import java.util.Collections;

/**
 * A number that changes whenever a definition is added, removed or renamed. Definitions travel by id, so a copy of the
 * game that lacks one the other names would fail as it meets it. It says nothing of a definition's numbers.
 */
public final class ContentFingerprint {
    private ContentFingerprint() {
    }

    public static int current() {
        var names = new ArrayList<>(Registry.names());
        // Skills are found through their tree, not in a registry.
        for (var hero : HeroClass.values())
            for (var node : SkillTrees.of(hero).nodes()) names.add("skill " + hero + " " + node.id());
        // Blocks travel by the names of their states.
        for (var state : Blocks.states()) names.add("state " + state.id());
        Collections.sort(names);
        return String.join("\n", names).hashCode();
    }
}
