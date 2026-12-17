package io.github.asdru22.fridium.content.abilities;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.*;

class AbilitiesTest {
    /**
     * The server sends an ability's id; each constant must come back from it.
     */
    @Test
    void everyConstantIsFoundByItsId() throws IllegalAccessException {
        for (var field : Abilities.class.getFields()) {
            if (!Modifier.isStatic(field.getModifiers()) || field.getType() != Ability.class) continue;
            var ability = (Ability) field.get(null);
            assertSame(ability, Abilities.get(ability.id()), field.getName());
        }
        assertThrows(IllegalArgumentException.class, () -> Abilities.get("no_such_ability"));
    }
}
