package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.perks.HealOnHit;
import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What a hit goes through on its way to health, and in which order: {@link HitResolver#land}.
 */
class HitStagesTest {
    private static final Vector2 AWAY = new Vector2(1, 0);
    private static final Hit TEN = new Hit(10, false, Hit.Kind.MELEE);

    private final World world = new World();
    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final Entity hero = actor(Team.HEROES);
    private final Entity monster = actor(Team.MONSTERS);
    /**
     * What the perks of this test were asked, in order.
     */
    private final List<String> heard = new ArrayList<>();

    private Entity actor(Team team) {
        return world.spawn()
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(team))
            .addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(PerksComponent.class, new PerksComponent(List.of()));
    }

    private static void give(Entity e, Perk... perks) {
        e.getComponent(PerksComponent.class).orElseThrow().add("test", perks);
    }

    private static void stat(Entity e, Stat stat, double value) {
        e.getComponent(StatsComponent.class).orElseThrow().with(stat, value);
    }

    private static double health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current();
    }

    private static Hit lastTaken(Entity e) {
        return e.getComponent(HitsTakenComponent.class).orElseThrow().hits.peek().hit();
    }

    /**
     * Notes each hook called and the damage it was given; adds {@code more} to hits dealt and taken.
     */
    private Perk listener(double more) {
        return new Perk() {
            @Override
            public Hit outgoing(Entity self, Entity target, Hit hit) {
                heard.add("outgoing " + hit.amount());
                return hit.withAmount(hit.amount() + more);
            }

            @Override
            public Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
                heard.add("incoming " + hit.amount());
                return hit.withAmount(hit.amount() + more);
            }

            @Override
            public boolean survives(Entity self, Entity attacker, Hit fatal) {
                heard.add("survives " + fatal.amount());
                return true;
            }

            @Override
            public void onBlock(HitResolver hits, Entity self, Entity attacker, Hit blocked) {
                heard.add("onBlock " + blocked.amount());
            }

            @Override
            public void onHit(HitResolver hits, Entity self, Entity target, Hit landed) {
                heard.add("onHit " + landed.amount());
            }

            @Override
            public void onHurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
                heard.add("onHurt " + landed.amount());
            }

            @Override
            public void onKill(HitResolver hits, Entity self, Entity victim, Hit killing, double excess) {
                heard.add("onKill");
            }
        };
    }

    private static Perk blocker() {
        return new Perk() {
            @Override
            public Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
                return hit.block();
            }
        };
    }

    @Test
    void aHitMeetsEveryStageInOrder() {
        give(monster, listener(10));
        give(hero, listener(20));
        stat(hero, Stat.DAMAGE_TAKEN, 50);
        stat(hero, Stat.DEFENSE, 100);
        hero.addComponent(AbsorbComponent.class, new AbsorbComponent(5, 1));
        hero.getComponent(HealthComponent.class).orElseThrow().set(20);

        // (10 + 10 + 20) * 1.5 / 2 = 30, less the 5 absorbed: 25 would kill it at 20 health.
        hits.land(monster, hero, TEN, AWAY, 0);
        assertEquals(List.of("outgoing 10.0", "incoming 20.0", "survives 25.0", "onHit 25.0", "onHurt 25.0"), heard);
        assertEquals(1, health(hero), 1e-9);
    }

    @Test
    void aDodgeComesAfterTheAttackersPerksAndBeforeTheTargets() {
        give(monster, listener(10));
        give(hero, listener(20));
        stat(hero, Stat.DODGE_CHANCE, 1);
        hits.land(monster, hero, TEN, AWAY, 1);
        assertEquals(List.of("outgoing 10.0"), heard);
        assertEquals(100, health(hero), 1e-9);
    }

    @Test
    void aBlockedHitDealsNothingAndRunsOnlyOnBlock() {
        give(monster, listener(10));
        give(hero, listener(0), blocker());
        hero.addComponent(AbsorbComponent.class, new AbsorbComponent(5, 1));
        hits.land(monster, hero, TEN, AWAY, 1);

        assertEquals(List.of("outgoing 10.0", "incoming 20.0", "onBlock 20.0"), heard);
        assertEquals(100, health(hero), 1e-9);
        assertEquals(5, hero.getComponent(AbsorbComponent.class).orElseThrow().amount, 1e-9);
        assertFalse(hero.hasComponent(KnockbackComponent.class));
        assertTrue(Combat.invulnerable(hero, monster), "one swing cannot reach it twice");
        assertEquals(new Hit(0, false, Hit.Kind.MELEE, Hit.Result.BLOCKED), lastTaken(hero));
    }

    @Test
    void aBlockedFollowUpGrantsNoFrames() {
        give(hero, blocker());
        hits.followUp(monster, hero, TEN, AWAY, 0);
        assertEquals(100, health(hero), 1e-9);
        assertFalse(Combat.invulnerable(hero, monster));
    }

    @Test
    void perksThatAnswerALandedHitStaySilentAtABlock() {
        give(hero, blocker(), new Thorns(4));
        give(monster, new HealOnHit(3));
        monster.getComponent(HealthComponent.class).orElseThrow().hurt(10);
        hits.land(monster, hero, TEN, AWAY, 0);
        assertEquals(90, health(monster), 1e-9);
    }

    @Test
    void twoFoesThatHitBackAtABlockStop() {
        var spiked = new Perk() {
            @Override
            public Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
                return hit.block();
            }

            @Override
            public void onBlock(HitResolver hits, Entity self, Entity attacker, Hit blocked) {
                heard.add("back");
                if (hits.canHit(self, attacker)) hits.land(self, attacker, TEN, AWAY, 0);
            }
        };
        give(hero, spiked);
        give(monster, spiked);
        hits.land(monster, hero, TEN, AWAY, 0);
        assertEquals(2, heard.size());
    }

    @Test
    void damageTakenChangesHitsBothWaysButNeverMakesImmune() {
        stat(hero, Stat.DAMAGE_TAKEN, 20);
        hits.followUp(monster, hero, TEN, AWAY, 0);
        assertEquals(88, health(hero), 1e-6);

        stat(hero, Stat.DAMAGE_TAKEN, -500);
        hits.followUp(monster, hero, TEN, AWAY, 0);
        assertEquals(86, health(hero), 1e-6);
    }

    @Test
    void anAbsorbShieldEmptiesBeforeHealthAndIsThenGone() {
        hero.addComponent(AbsorbComponent.class, new AbsorbComponent(15, 5));
        hits.followUp(monster, hero, TEN, AWAY, 0);
        assertEquals(100, health(hero), 1e-9);
        assertEquals(5, hero.getComponent(AbsorbComponent.class).orElseThrow().amount, 1e-9);
        assertEquals(0, lastTaken(hero).amount(), 1e-9);

        hits.followUp(monster, hero, TEN, AWAY, 0);
        assertEquals(95, health(hero), 1e-9);
        assertFalse(hero.hasComponent(AbsorbComponent.class));
        assertEquals(5, lastTaken(hero).amount(), 1e-9);
    }

    @Test
    void onlyHealthLostCountsAsDamageDealtAndTaken() {
        double[] counted = {0, 0};
        var recorded = new HitResolver(new SplittableRandom(1), new CombatRecord() {
            @Override
            public void damageDealt(int connection, double amount) {
                counted[0] += amount;
            }

            @Override
            public void damageTaken(int connection, double amount) {
                counted[1] += amount;
            }
        });
        hero.addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(1));
        monster.addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(2));
        hero.addComponent(AbsorbComponent.class, new AbsorbComponent(4, 5));
        recorded.followUp(monster, hero, TEN, AWAY, 0);
        assertEquals(6, counted[0], 1e-9);

        give(hero, listener(0));
        recorded.followUp(monster, hero, new Hit(1000, false, Hit.Kind.MELEE), AWAY, 0);
        assertEquals(1, health(hero), 1e-9);
        assertEquals(99, counted[0], 1e-9, "the health it kept was not taken");
        assertEquals(99, counted[1], 1e-9);
    }

    @Test
    void aSurvivedHitIsNoKillAndOnlyOnePerkSpendsItsRescue() {
        give(monster, listener(0));
        give(hero, listener(0), listener(0));
        hits.land(monster, hero, new Hit(1000, false, Hit.Kind.MELEE), AWAY, 0);
        assertEquals(1, health(hero), 1e-9);
        assertEquals(1, heard.stream().filter(h -> h.startsWith("survives")).count());
        assertFalse(heard.contains("onKill"));
    }

    @Test
    void aPerkMayTakeItselfAwayWhileItRuns() {
        var perks = hero.getComponent(PerksComponent.class).orElseThrow();
        var last = listener(0);
        perks.add("once", new Perk() {
            @Override
            public boolean survives(Entity self, Entity attacker, Hit fatal) {
                perks.remove("once");
                return true;
            }
        });
        perks.add("last", last);
        hits.followUp(monster, hero, new Hit(1000, false, Hit.Kind.MELEE), AWAY, 0);
        assertEquals(1, health(hero), 1e-9);
        assertEquals(List.of(last), perks.all());
    }

    @Test
    void aHitNobodyDealtStillMeetsTheTargetsPerks() {
        give(hero, listener(5));
        hits.land(null, hero, TEN, AWAY, 0);
        assertEquals(85, health(hero), 1e-9);
    }
}
