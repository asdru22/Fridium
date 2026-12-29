package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.combat.DamageLedgerComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.content.pets.Pets;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import java.util.OptionalInt;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class CreditTest {
    private final World world = new World();
    private final HitResolver hits = new HitResolver(new SplittableRandom(1));

    private Entity hero(int connection) {
        return world.spawn()
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES))
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(connection));
    }

    private Entity mob(double health) {
        return world.spawn()
            .addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS))
            .addComponent(HealthComponent.class, new HealthComponent(health));
    }

    @Test
    void heroCountsForItsOwnPlayer() {
        assertEquals(OptionalInt.of(3), Credit.ownerOf(hero(3)));
    }

    @Test
    void petAndTotemCountForTheirOwnersPlayer() {
        var owner = hero(2);
        var pet = world.spawn().addComponent(FollowOwnerComponent.class, new FollowOwnerComponent(owner, Pets.WOLF, 5));
        var totem = world.spawn().addComponent(TotemComponent.class, new TotemComponent(Totems.SENTRY, owner, "test"));
        var totemOfPet = world.spawn().addComponent(TotemComponent.class, new TotemComponent(Totems.SENTRY, pet, "test"));
        assertEquals(OptionalInt.of(2), Credit.ownerOf(pet));
        assertEquals(OptionalInt.of(2), Credit.ownerOf(totem));
        assertEquals(OptionalInt.of(2), Credit.ownerOf(totemOfPet));
    }

    @Test
    void mobsAndNobodyCountForNoPlayer() {
        assertTrue(Credit.ownerOf(mob(10)).isEmpty());
        assertTrue(Credit.ownerOf(null).isEmpty());
    }

    @Test
    void landedHitsAreCreditedAndOverkillIsCapped() {
        var a = hero(1);
        var b = hero(2);
        var orc = mob(30);
        hits.land(a, orc, new Hit(10, false, Hit.Kind.MELEE), new Vector2(), 0);
        orc.removeComponent(io.github.asdru22.fridium.components.combat.InvulnerableComponent.class);
        hits.land(b, orc, new Hit(500, false, Hit.Kind.MELEE), new Vector2(), 0);

        var ledger = orc.getComponent(DamageLedgerComponent.class).orElseThrow();
        assertEquals(10, ledger.damageBy(1), 1e-9);
        assertEquals(20, ledger.damageBy(2), 1e-9, "only the health that was left");
        assertEquals(Set.of(1, 2), ledger.players());
    }

    @Test
    void mobHittingAHeroCreditsNobody() {
        var orc = world.spawn()
            .addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS));
        var hero = hero(1).addComponent(HealthComponent.class, new HealthComponent(100));
        hits.land(orc, hero, new Hit(10, false, Hit.Kind.MELEE), new Vector2(), 0);
        assertFalse(hero.hasComponent(DamageLedgerComponent.class));
    }
}
