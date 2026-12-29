package io.github.asdru22.fridium.components.ability;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitWaits;
import io.github.asdru22.fridium.content.abilities.WireUpgrade;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Server side: an electric wire near the ground that hurts the foes of its owner who touch it, or a field of three
 * around whatever is inside, on an entity of its own with a
 * {@link io.github.asdru22.fridium.components.physics.TransformComponent} at its {@link #middle}.
 * {@link io.github.asdru22.fridium.systems.ability.WireSystem} runs it.
 */
public final class WireComponent implements Component {
    public final Entity owner;
    /**
     * What it deals to a foe each time, before its {@link #upgrades} change it.
     */
    public final Hit hit;
    /**
     * The points on the ground it runs between, in order, with nothing in its way as it was strung.
     */
    public final List<Vector3> corners;
    /**
     * Whether it is a field: it also runs from its last corner to its first, and reaches everyone inside.
     */
    public final boolean closed;
    /**
     * What its owner's skills added as it was strung.
     */
    public final List<WireUpgrade> upgrades;
    /**
     * The point in the middle of its corners.
     */
    public final Vector3 middle = new Vector3();
    /**
     * Seconds until it is gone.
     */
    public float left;
    /**
     * Another one took its place: it goes at once, and its time does not count as up.
     */
    public boolean replaced;
    /**
     * How far it has closed in on its middle, from 0, as strung, to 1, as small as it gets.
     */
    public float closedIn;
    /**
     * The living foes that touched it, or were inside, a tick ago.
     */
    public final Set<Entity> caught = new LinkedHashSet<>();
    /**
     * Everyone who took a hit of it so far.
     */
    public final Set<Entity> hurt = new HashSet<>();
    /**
     * Whom it hurt a moment ago.
     */
    public final HitWaits waits = new HitWaits();
    /**
     * Its corners as it was strung.
     */
    private final List<Vector3> strung;
    /**
     * Seconds {@link #extend} added so far.
     */
    private float extended;

    public WireComponent(Entity owner, Hit hit, List<Vector3> corners, boolean closed, float seconds,
                         List<WireUpgrade> upgrades) {
        this.owner = owner;
        this.hit = hit;
        this.corners = corners.stream().map(Vector3::new).toList();
        this.strung = corners.stream().map(Vector3::new).toList();
        this.closed = closed;
        this.left = seconds;
        this.upgrades = upgrades;
        for (var corner : corners) middle.mulAdd(corner, 1f / corners.size());
    }

    /**
     * Draws its corners in toward its middle, until it is {@code size} times as large as it was strung.
     */
    public void resize(float size) {
        for (int i = 0; i < corners.size(); i++) corners.get(i).set(middle).lerp(strung.get(i), size);
    }

    /**
     * Makes it stay {@code seconds} longer, but never more than {@code max} seconds longer in all.
     */
    public void extend(float seconds, float max) {
        float added = Math.clamp(max - extended, 0, seconds);
        extended += added;
        left += added;
    }
}
