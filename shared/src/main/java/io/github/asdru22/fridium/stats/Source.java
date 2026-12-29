package io.github.asdru22.fridium.stats;

public sealed interface Source {
    record Item(String name) implements Source {
    }

    /**
     * An armor set's tier bonuses, named by the set's id.
     */
    record Set(String name) implements Source {
    }

    record Effect(String name) implements Source {
    }

    record Base() implements Source {
    }

    record Skill(String name) implements Source {
    }
}
