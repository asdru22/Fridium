package io.github.asdru22.fridium.screens.splash;

/**
 * When everything on the {@link SplashScreen} happens, in seconds since it opened: the star starts as one of its cells
 * and gets the others one at a time, each popping out and easing back in. It crouches, jumps and lands higher than it
 * started, and the name shows below it at that moment; then the pattern behind fades in, everything rests a moment and
 * fades out.
 */
final class SplashTimeline {
    /**
     * From one cell of the star to the next.
     */
    private static final float CELL = 0.2f;
    /**
     * How long a new cell takes to pop out of the star, and to ease back into it.
     */
    private static final float POP_OUT = 0.07f, POP_BACK = 0.3f;
    /**
     * Font pixels a new cell pops out.
     */
    private static final float POP = 12;
    private static final float CROUCH_START = (Asanoha.CELLS - 1) * CELL + POP_OUT + POP_BACK + 0.05f;
    private static final float CROUCH = 0.14f;
    private static final float JUMP_START = CROUCH_START + CROUCH;
    /**
     * How long the star rises.
     */
    private static final float RISE = 0.32f;
    /**
     * Font pixels the star sinks before it jumps.
     */
    private static final float CROUCH_DEPTH = 4;
    /**
     * Font pixels the star gets above where it lands.
     */
    private static final float OVERSHOOT = 30;
    private static final float PATTERN = 0.9f;
    private static final float REST = 0.9f;
    private static final float FADE = 0.25f;

    /**
     * Font pixels the star lands above where it started, and gets at most.
     */
    private final float landing, top;
    private final float landed, patternDone, fadeStart;

    /**
     * @param landing font pixels the star lands above where it started
     */
    SplashTimeline(float landing) {
        this.landing = landing;
        top = landing + OVERSHOOT;
        // It falls as fast as it rose, only less far.
        landed = JUMP_START + RISE + RISE * (float) Math.sqrt(OVERSHOOT / top);
        patternDone = landed + PATTERN;
        fadeStart = patternDone + REST;
    }

    /**
     * How many cells of the star are there.
     */
    int cells(float time) {
        return Math.min(Asanoha.CELLS, 1 + (int) (time / CELL));
    }

    /**
     * Font pixels the star's cell {@code index} is out of its place, away from the middle.
     */
    float pop(int index, float time) {
        float since = time - index * CELL;
        if (since < POP_OUT) {
            float left = 1 - share(since, 0, POP_OUT);
            return POP * (1 - left * left);
        }
        return POP * (1 + (float) Math.cos(Math.PI * share(since, POP_OUT, POP_BACK))) / 2;
    }

    /**
     * Font pixels the star is above where it started, negative while it crouches.
     */
    float height(float time) {
        if (time < JUMP_START) return -CROUCH_DEPTH * (float) Math.sin(Math.PI * share(time, CROUCH_START, CROUCH));
        if (time >= landed) return landing;
        float fromTop = (time - JUMP_START) / RISE - 1;
        return top * (1 - fromTop * fromTop);
    }

    /**
     * Whether the star is back down from its jump, which is when the name shows.
     */
    boolean hasLanded(float time) {
        return time >= landed;
    }

    /**
     * How far the pattern behind has come in, 0-1.
     */
    float pattern(float time) {
        return share(time, landed, PATTERN);
    }

    /**
     * How much of everything is left, 1 until it fades out to 0.
     */
    float visible(float time) {
        return 1 - share(time, fadeStart, FADE);
    }

    float end() {
        return fadeStart + FADE;
    }

    private static float share(float time, float start, float length) {
        return Math.clamp((time - start) / length, 0, 1);
    }
}
