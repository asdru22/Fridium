package io.github.asdru22.fridium.combat;

/**
 * Which side an entity fights on. Members of one team never hit each other: there is no friendly fire.
 */
public enum Team {
    /**
     * A hit protects its members from everyone for a moment, so a pack striking at once lands one blow.
     */
    HEROES(false),
    /**
     * A hit protects its members only from whoever dealt it, so teammates striking the same mob never cancel each
     * other's hits.
     */
    MONSTERS(true);

    /**
     * Whether the invulnerability frames of its members ({@link Combat#INVULNERABILITY}) stop only the attacker whose
     * hit gave them.
     */
    public final boolean framesPerAttacker;

    Team(boolean framesPerAttacker) {
        this.framesPerAttacker = framesPerAttacker;
    }
}
