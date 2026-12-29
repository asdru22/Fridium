package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.ecs.Component;

public record AttackerComponent(Hit.Kind kind) implements Component {
}
