package io.github.asdru22.fridium.content.skills;

import java.util.List;

/**
 * Why a skill cannot be unlocked yet, as data: {@link SkillTree#shut} finds it, and the skill tree screen words it
 * without checking anything again.
 */
public sealed interface Shut {
    /**
     * {@code rival}, unlocked, keeps the skill locked until the whole tree is reset.
     */
    record Rival(SkillNode rival) implements Shut {
    }

    /**
     * Skills it hangs below are missing: all of {@code missing} are needed, or any one of them if {@code anyOne}.
     */
    record Needs(List<SkillNode> missing, boolean anyOne) implements Shut {
        public Needs {
            missing = List.copyOf(missing);
        }
    }

    /**
     * The ability it touches is not unlocked.
     */
    record Ability(SkillNode ability) implements Shut {
    }

    /**
     * Only {@code owned} of the {@code needed} skills of {@code archetype} are unlocked.
     */
    record Gate(Archetype archetype, int owned, int needed) implements Shut {
    }

    /**
     * Everything else is met, but it costs {@code missing} points more than are left.
     */
    record Points(int missing) implements Shut {
    }
}
