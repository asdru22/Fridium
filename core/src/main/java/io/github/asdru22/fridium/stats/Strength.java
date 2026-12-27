package io.github.asdru22.fridium.stats;

import io.github.asdru22.fridium.content.progression.ItemGrowth;

/**
 * What the levels of a hero's items make of the flat numbers of its abilities, artefacts and totems, which have no level
 * of their own. Damage always follows the worn weapon; heals follow what they come from.
 *
 * @param damage what flat damage is multiplied by
 * @param heal   what a fixed heal is multiplied by
 */
public record Strength(double damage, double heal) {
    /**
     * Everything as defined: no weapon worn, and anyone who wears nothing, such as a mob.
     */
    public static final Strength NONE = new Strength(1, 1);

    /**
     * That of the abilities of a hero whose worn weapon has {@code level}.
     */
    public static Strength ofWeapon(int level) {
        return new Strength(ItemGrowth.damage(level), ItemGrowth.health(level));
    }

    /**
     * That of an artefact of {@code level} worn by a hero of this strength: it deals damage as the weapon says, and
     * heals as its own level says.
     */
    public Strength ofArtefact(int level) {
        return new Strength(damage, ItemGrowth.health(level));
    }
}
