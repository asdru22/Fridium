package io.github.asdru22.fridium.components;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.combat.Hit;

public record Attacker(Hit.Kind kind) implements Component {
}