package io.github.asdru22.fridium.components.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Combo;
import io.github.asdru22.fridium.components.control.ControlComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: the strikes still to come of an attacker's last melee attack, from its weapon's {@link Combo}.
 * They hit what the first strike hit, even if it has since been pushed out of reach.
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
}
