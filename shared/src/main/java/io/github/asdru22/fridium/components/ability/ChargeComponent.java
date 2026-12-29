package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.combat.HeldWeapon;
import io.github.asdru22.fridium.components.control.ControlComponent;

/**
 * A Light Beam its hero is charging ({@link io.github.asdru22.fridium.content.abilities.ChargedShotAbility}), until it
 * attacks. {@link io.github.asdru22.fridium.systems.ability.ChargeSystem} runs it. Server side.
 */
public final class ChargeComponent implements ControlComponent {
    /**
     * The weapon worn as it began: with another one in hand it is lost.
     */
    public final HeldWeapon weapon;
    /**
     * How full it is, from 0 to 1.
     */
    public float full;
    /**
     * How far it went beyond full, from 0 to 1, as long as something its hero has lets it, and the flat damage that
     * adds.
     */
    public float over;
    public double extra;
    /**
     * Seconds since it was full.
     */
    public float past;
    /**
     * Whether what holds it takes mana of its own all the time, as a beam does: then growing beyond full takes none.
     */
    public boolean paid;

    public ChargeComponent(HeldWeapon weapon) {
        this.weapon = weapon;
    }
}
