package io.github.asdru22.fridium.content.enemies;

import io.github.asdru22.fridium.ecs.Entity;

import java.util.List;

/**
 * Several abilities of one mob. Those that need it to stand still take turns by themselves: one that started makes it
 * {@link io.github.asdru22.fridium.components.ai.CommittedComponent committed}.
 */
public record Arsenal(List<MobAbility> abilities) implements MobAbility {
    public Arsenal {
        abilities = List.copyOf(abilities);
    }

    static Arsenal of(MobAbility... abilities) {
        return new Arsenal(List.of(abilities));
    }

    @Override
    public void give(Entity mob) {
        for (var ability : abilities) ability.give(mob);
    }
}
