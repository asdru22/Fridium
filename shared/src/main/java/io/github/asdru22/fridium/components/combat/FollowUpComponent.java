package io.github.asdru22.fridium.components.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Combo;
import io.github.asdru22.fridium.combat.WeaponAttack;
import io.github.asdru22.fridium.components.control.ControlComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: the strikes still to come of an attacker's last melee attack, from its weapon's {@link Combo}.
 * They hit what the first strike hit, as long as it is still in {@link #range}. What the strikes push it away counts for
 * them, not against them.
 */
public final class FollowUpComponent implements ControlComponent {
    public final List<Entity> targets = new ArrayList<>();
    /**
     * The aim of the attack, on the f and g axes.
     */
    public final Vector2 dir = new Vector2();
    /**
     * The strikes of the attack; {@link Combo#SINGLE} once none are left.
     */
    public Combo combo = Combo.SINGLE;
    /**
     * Index in {@link #combo} of the next strike; done once it reaches {@link Combo#strikes}.
     */
    public int next = 1;
    /**
     * Seconds until the next one.
     */
    public float timer;
    public float knockback;
    /**
     * Tiles the attack reaches, from the middle of the attacker.
     */
    public float range;
    /**
     * Whether walls do not stop its strikes, as its weapon says.
     */
    public boolean throughWalls;
    /**
     * The attack all its strikes are of, whatever weapon the attacker holds by now; null if it deals no damage.
     */
    public WeaponAttack attack;

    /**
     * Seconds until the last strike is made; 0 once none are left.
     */
    public float left() {
        int strikes = combo.strikes() - next;
        return strikes <= 0 ? 0 : timer + (strikes - 1) * combo.interval();
    }
}
