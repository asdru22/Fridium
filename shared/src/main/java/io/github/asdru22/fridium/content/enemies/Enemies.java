package io.github.asdru22.fridium.content.enemies;

import io.github.asdru22.fridium.combat.Crash;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.Reinforcements;
import io.github.asdru22.fridium.combat.Rush;
import io.github.asdru22.fridium.combat.Slam;
import io.github.asdru22.fridium.combat.Strike;
import io.github.asdru22.fridium.combat.strikes.MeleeBlow;
import io.github.asdru22.fridium.combat.strikes.ShotBlow;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.content.ActorSounds;
import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.progression.XpDrop;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Collection;

/**
 * Every enemy in the game. Add a new one here to make it known to both server and clients.
 */
public final class Enemies {
    /**
     * Declared before the constants: each registers itself here as {@link EnemyBuilder#register} builds it.
     */
    static final Registry<String, EnemyDef> REGISTRY = new Registry<>("enemy", EnemyDef::id);

    /**
     * Slower than the player, so they can be outrun: it notices a player at 7 tiles and gives up past 9, but a hit keeps
     * it after the attacker for 8 s wherever they go. Wanders within 3 tiles of its spawn point meanwhile. Strikes a body
     * within 1.05 tiles of its middle after a 0.3 s wind-up, at most every 1.2 s. Hops a full block, where heroes must jump; the hop peaks
     * about 1.35 blocks up under a hero's gravity. Gives each player 5 to 10 XP and
     * drops each 1 to 4 coins.
     */
    public static final EnemyDef ORC = EnemyDef.builder("orc")
        .look(Sprites.CHARACTERS_ORC)
        .sounds(ActorSounds.creature(Sounds.ATTACK_ORC))
        .stat(Stat.MAX_HEALTH, 50)
        .stat(Stat.DAMAGE, 11)
        .stat(Stat.DEFENSE, 5)
        .attackKind(Hit.Kind.MELEE)
        .chase(new EnemyDef.Chase(3.1f, 7, 9, 0.8f).roaming(3))
        .strike(new Strike(1.05f, 0.3f, 1.2f, 0.3f, new MeleeBlow()))
        .hop(new EnemyDef.Hop(9, 1))
        .loot(LootTables.MOB)
        .xp(new XpDrop(5, 10))
        .coins(new CoinDrop(1, 4))
        .facing(FacingComponent.Direction.DOWN_LEFT)
        .register();

    /**
     * An orc with a spear: strikes a body within 1.65 tiles, past a sword's reach, after a longer wind-up that leaves time to step
     * in or out. Hits a little harder than {@link #ORC} and takes a little less.
     */
    public static final EnemyDef ORC_LANCER = EnemyDef.builder("orc_lancer")
        .look(Sprites.CHARACTERS_ORC_LANCER)
        .sounds(ActorSounds.creature(Sounds.ATTACK_ORC))
        .stat(Stat.MAX_HEALTH, 45)
        .stat(Stat.DAMAGE, 14)
        .stat(Stat.DEFENSE, 4)
        .attackKind(Hit.Kind.MELEE)
        .chase(new EnemyDef.Chase(3.0f, 7, 9, 1.5f).roaming(3))
        .strike(new Strike(1.65f, 0.45f, 1.5f, 0.4f, new MeleeBlow()))
        .hop(new EnemyDef.Hop(9, 1))
        .loot(LootTables.MOB)
        .xp(new XpDrop(6, 12))
        .coins(new CoinDrop(1, 5))
        .facing(FacingComponent.Direction.DOWN_LEFT)
        .ability(new SpearWall(1.65f, 0.4))
        .register();

    /**
     * A big orc with a heavy blade: slow and tough, its blow hurts and throws far but is long to wind up. Worth about
     * twice an {@link #ORC}. It also rushes, at a lone player too, 6 tiles in half a second at a hero 2 to 6 tiles
     * away, a second after its line showed, for twice its damage, at most every 10 s.
     */
    public static final EnemyDef ORC_BRUTE = EnemyDef.builder("orc_brute")
        .look(Sprites.CHARACTERS_ORC_BRUTE)
        .sounds(ActorSounds.creature(Sounds.ATTACK_BRUTE))
        .stat(Stat.MAX_HEALTH, 110)
        .stat(Stat.DAMAGE, 22)
        .stat(Stat.DEFENSE, 10)
        .attackKind(Hit.Kind.MELEE)
        .chase(new EnemyDef.Chase(2.2f, 6, 8, 0.8f).roaming(2))
        .strike(new Strike(1.15f, 0.65f, 2.0f, 1.0f, new MeleeBlow()))
        .hop(new EnemyDef.Hop(9, 1))
        .loot(LootTables.MOB)
        .xp(new XpDrop(10, 18))
        .coins(new CoinDrop(2, 7))
        .facing(FacingComponent.Direction.DOWN_LEFT)
        .ability(new BullRush(new Rush(2, 6, 1, 12, 2, 2.5f, 10)))
        .register();

    /**
     * A quick, frail orc with a slingshot: notices players further off, stops 4 tiles away and slings a stone at
     * a body within 4.65.
     */
    public static final EnemyDef ORC_SCOUT = EnemyDef.builder("orc_scout")
        .look(Sprites.CHARACTERS_ORC_SCOUT)
        .sounds(ActorSounds.creature(null))
        .stat(Stat.MAX_HEALTH, 30)
        .stat(Stat.DAMAGE, 8)
        .stat(Stat.DEFENSE, 2)
        .attackKind(Hit.Kind.RANGED)
        .chase(new EnemyDef.Chase(3.0f, 8, 10, 4).roaming(4))
        .strike(new Strike(4.65f, 0.5f, 2.0f, 0.2f, new ShotBlow(Projectiles.STONE, 9)))
        .hop(new EnemyDef.Hop(9, 1))
        .loot(LootTables.MOB)
        .xp(new XpDrop(5, 10))
        .coins(new CoinDrop(1, 4))
        .facing(FacingComponent.Direction.DOWN_LEFT)
        .register();

    /**
     * The boss of the grass and castle zones: slow, strong and armored from the front while a pillar of his arena stands.
     * He charges heroes 2 to 12 tiles away, faster than anyone runs and through cover too: into a pillar, and it falls and
     * leaves him stunned for 5 s.
     * He slams the floor around him, from which only a pillar or distance saves, as no jump gets far enough up near him, and calls up to 2 orcs, one more per
     * further player. With no pillar left his armor is off, and he is faster, stronger and warns of a
     * charge for less. How long that takes and how often a hero alone wins, 4 to 7 careful fights of 10, is worked out in
     * {@code WarlordBalanceTest}. Drawn as a large brute until he has a sprite of his own.
     */
    public static final EnemyDef ORC_WARLORD = EnemyDef.builder("orc_warlord")
        .look(Sprites.CHARACTERS_ORC_BRUTE)
        .sounds(ActorSounds.creature(Sounds.ATTACK_BRUTE))
        .stat(Stat.MAX_HEALTH, 620)
        .stat(Stat.DAMAGE, 14)
        .stat(Stat.DEFENSE, 10)
        .attackKind(Hit.Kind.MELEE)
        .chase(new EnemyDef.Chase(2.2f, 10, 40, 1))
        .strike(new Strike(2, 0.65f, 2.0f, 1.0f, new MeleeBlow()))
        .hop(new EnemyDef.Hop(9, 1))
        .loot(LootTables.MOB)
        .xp(new XpDrop(90, 110))
        .coins(new CoinDrop(30, 45))
        .facing(FacingComponent.Direction.DOWN_LEFT)
        .ability(Arsenal.of(
            new PillarBound(Effects.ARMORED, Effects.ENRAGED),
            new BullRush(new Rush(2, 12, 0.7f, 18, 1.6, 2.5f, 9).unstoppable().throughCover().reaching(0.45f)
                .hurriedBy(Effects.ENRAGED, 0.5f)
                .endingWith(new Crash(Effects.STUNNED, 5))),
            new GroundSlam(new Slam(2.9f, HitArea.blow(new Sphere(4.4f)), 1.2f, 1.4, 1, 10.5f)),
            new CallToArms(new Reinforcements(ORC, 2, 1, 12, 25, 1.2f, Effects.CALLING))))
        .boss()
        .scale(1.7f)
        .register();

    /**
     * Target practice for the lobby: stands still, never strikes, cannot die and gives nothing. Its health refills after
     * 3 s without a hit.
     */
    public static final EnemyDef DUMMY = EnemyDef.builder("dummy")
        .look(Sprites.CHARACTERS_TRAINING_DUMMY)
        .sounds(ActorSounds.OBJECT)
        .stat(Stat.MAX_HEALTH, 1000)
        .facing(FacingComponent.Direction.UP_RIGHT)
        .refill(3)
        .register();

    private Enemies() {
    }

    /**
     * The enemy the server called {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static EnemyDef byId(String id) {
        return REGISTRY.get(id);
    }

    public static Collection<EnemyDef> all() {
        return REGISTRY.all();
    }
}
