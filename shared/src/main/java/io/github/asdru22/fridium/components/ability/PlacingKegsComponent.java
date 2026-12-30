package io.github.asdru22.fridium.components.ability;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.control.ControlComponent;
import io.github.asdru22.fridium.content.abilities.KegAbility;

/**
 * Server side: its hero just cast {@code ability}, whose kegs are to stand {@code at}.
 * {@link io.github.asdru22.fridium.systems.ability.KegSystem} puts them there in the same tick and removes this.
 */
public record PlacingKegsComponent(KegAbility ability, Vector2 at) implements ControlComponent {
}
