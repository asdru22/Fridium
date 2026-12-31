package io.github.asdru22.fridium.content.props;

import io.github.asdru22.fridium.content.level.Ref;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sprites.SpriteRef;

/**
 * Builds a {@link PropDef}, started by {@link PropDef#builder}. Only its look must be set.
 */
public final class PropBuilder {
    private final String id;
    private PropLook look;
    private int shadow;
    private boolean upright;
    private Reach.Range reach;
    private PropDef.Hold hold;
    private int mark;
    private SoundRef arrival, departure;
    private PropDef.Placing placing;
    private boolean live;

    PropBuilder(String id) {
        this.id = id;
    }

    /**
     * Always drawn as the still {@code sprite}.
     */
    public PropBuilder sprite(SpriteRef sprite) {
        return look(PropLook.always(PropPicture.still(sprite)));
    }

    public PropBuilder look(PropLook look) {
        this.look = look;
        return this;
    }

    /**
     * Width of its shadow in game pixels; none if never called.
     */
    public PropBuilder shadow(int shadow) {
        this.shadow = shadow;
        return this;
    }

    /**
     * It is sorted among actors ({@link PropDef#upright}).
     */
    public PropBuilder upright() {
        upright = true;
        return this;
    }

    /**
     * A hero uses it from at most {@code radius} tiles away on the floor and {@code height} above or below.
     */
    public PropBuilder reach(float radius, float height) {
        reach = new Reach.Range(radius, height);
        return this;
    }

    /**
     * The button is held on it for {@code seconds}, with {@code cursor} shown over it in reach.
     */
    public PropBuilder hold(float seconds, SpriteRef cursor) {
        hold = new PropDef.Hold(seconds, cursor);
        return this;
    }

    /**
     * It is on the minimap as a dot of colour {@code rgba} ({@code 0xRRGGBBAA}).
     */
    public PropBuilder mark(int rgba) {
        mark = rgba;
        return this;
    }

    public PropBuilder arrival(SoundRef arrival) {
        this.arrival = arrival;
        return this;
    }

    public PropBuilder departure(SoundRef departure) {
        this.departure = departure;
        return this;
    }

    /**
     * Something about it changes all the time ({@link PropDef#live}).
     */
    public PropBuilder live() {
        live = true;
        return this;
    }

    /**
     * Maps place it, naming nothing.
     */
    public PropBuilder placed() {
        return placed(Ref.NONE, null, false);
    }

    /**
     * Maps place it, each naming a {@code ref}.
     */
    public PropBuilder placed(Ref ref) {
        return placed(ref, null, false);
    }

    /**
     * Maps place it, each naming a {@code ref}, {@code fallback} where the map does not say.
     */
    public PropBuilder placed(Ref ref, String fallback) {
        return placed(ref, fallback, false);
    }

    /**
     * Maps place it, each naming a {@code ref} and turned as the map says.
     */
    public PropBuilder placedTurned(Ref ref) {
        return placed(ref, null, true);
    }

    private PropBuilder placed(Ref ref, String fallback, boolean turns) {
        placing = new PropDef.Placing(ref, fallback, turns);
        return this;
    }

    /**
     * The prop, without registering it: for one-off props in tests.
     */
    public PropDef build() {
        return new PropDef(id, look, shadow, upright, reach, hold, mark, arrival, departure, placing, live);
    }

    /**
     * The prop, registered in {@link Props}: only call it for a constant there.
     */
    PropDef register() {
        return Props.REGISTRY.register(build());
    }
}
