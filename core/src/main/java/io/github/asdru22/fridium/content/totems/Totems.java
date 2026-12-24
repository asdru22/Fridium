package io.github.asdru22.fridium.content.totems;

import io.github.asdru22.fridium.combat.totems.HealAllies;
import io.github.asdru22.fridium.combat.totems.ShieldAllies;
import io.github.asdru22.fridium.combat.totems.ShootNearest;
import io.github.asdru22.fridium.combat.totems.TauntFoes;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.DomeLook;
import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.Collection;

/**
 * Every totem in the game. Add a new one here to make it known to both server and clients.
 */
public final class Totems {
    /**
     * Declared before the constants: each registers itself here as {@link TotemBuilder#register} builds it.
     */
    static final Registry<String, TotemDef> REGISTRY = new Registry<>("totem", TotemDef::id);

    /**
     * For 10 seconds, shoots a bolt at the nearest foe within 6 tiles every 0.7 seconds, 5 damage each.
     */
    public static final TotemDef SENTRY = TotemDef.builder("sentry")
        .sprite(Sprites.MISSING_ENTITY)
        .lifetime(10)
        .period(0.7f)
        .radius(6)
        .area(AreaLook.REACH)
        .action(new ShootNearest(Projectiles.BOLT, 10, 5, 0.2f))
        .register();
    /**
     * Every second for 8 seconds, heals each ally within 2.5 tiles by 4.
     */
    public static final TotemDef HEALING = TotemDef.builder("healing")
        .sprite(Sprites.MISSING_ENTITY)
        .lifetime(8)
        .period(1)
        .radius(2.5f)
        .area(AreaLook.HEALING)
        .action(new HealAllies(4))
        .register();
    /**
     * For 10 seconds, shields each ally within 5 tiles under a dome: {@link Effects#SHIELDED}, +5 defense, while it
     * stays inside and half a second after it leaves.
     */
    public static final TotemDef SHIELD = TotemDef.builder("shield")
        .sprite(Sprites.MISSING_ENTITY)
        .lifetime(10)
        .period(0.25f)
        .radius(5)
        .area(DomeLook.SHIELD)
        .action(new ShieldAllies(Effects.SHIELDED, 0.5f))
        .register();

    /**
     * Every second for 10 seconds, heals each ally within 4 tiles by 4 under a dome.
     */
    public static final TotemDef MENDING = TotemDef.builder("mending")
        .sprite(Sprites.MISSING_ENTITY)
        .lifetime(10)
        .period(1)
        .radius(4)
        .area(DomeLook.MENDING)
        .action(new HealAllies(4))
        .register();

    /**
     * For 10 seconds, taunts every foe within 5 tiles onto itself. It has as much health as its owner.
     */
    public static final TotemDef TAUNT = TotemDef.builder("taunt")
        .sprite(Sprites.MISSING_ENTITY)
        .lifetime(10)
        .period(0.5f)
        .radius(5)
        .healthShare(1)
        .area(AreaLook.DANGER)
        .action(new TauntFoes(1))
        .register();

    private Totems() {
    }

    /**
     * The totem the server called {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static TotemDef get(String id) {
        return REGISTRY.get(id);
    }

    public static Collection<TotemDef> all() {
        return REGISTRY.all();
    }
}
