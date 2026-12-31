package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.artefacts.PlantTotem;
import io.github.asdru22.fridium.combat.dashes.Passing;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.Strength;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the {@code SKILL} stats do to the abilities that read them.
 */
class AbilityStatsTest {
    private static final Ability TOTEM = new TotemAbility("test", 30, Totems.SHIELD);

    private final World world = new World();
    private final StatsComponent stats = new StatsComponent().with(Stat.MAX_HEALTH, 100);
    private final Entity caster = world.spawn()
        .addComponent(TransformComponent.class, new TransformComponent(0, 0, Level.FLOOR_H))
        .addComponent(StatsComponent.class, stats);

    @Test
    void manaCutsLowerTheCostButNeverBelowNothing() {
        double dash = Abilities.DASH.manaCost(stats);
        stats.with(Stat.DASH_MANA_CUT, 8).with(Stat.TOTEM_MANA_CUT, 10);
        assertEquals(dash - 8, Abilities.DASH.manaCost(stats));
        assertEquals(20, TOTEM.manaCost(stats));
        assertEquals(20, TOTEM.price(caster), "a cast takes what the description says");
        stats.with(Stat.DASH_MANA_CUT, 1000).with(Stat.TOTEM_MANA_CUT, 1000);
        assertEquals(0, Abilities.DASH.manaCost(stats));
        assertEquals(0, TOTEM.manaCost(stats));
    }

    @Test
    void aSkillsDescriptionFollowsTheCost() {
        var skill = SkillNode.ability("test", 1, "RRL", TOTEM);
        assertEquals(30, skill.description().args().args(stats).get("mana"));
        stats.with(Stat.TOTEM_MANA_CUT, 10);
        assertEquals(20, skill.description().args().args(stats).get("mana"));
    }

    @Test
    void dashPowerRaisesTheDamageDealtAndDescribed() {
        stats.with(Stat.DASH_POWER, 20);
        Abilities.DASH.cast(world, caster, new Vector3(3, 0, Level.FLOOR_H));
        var hits = assertInstanceOf(Passing.class, caster.getComponent(DashComponent.class).orElseThrow().hits);
        double dealt = hits.blow.hit().amount();
        assertEquals(DashAbility.DAMAGE * 1.2, dealt, 1e-9);
        assertEquals(dealt, Abilities.DASH.args(stats).get("damage"), 1e-9);
    }

    @Test
    void totemStatsReachTheTotemsOfAbilitiesButNotOfArtefacts() {
        stats.with(Stat.TOTEM_SECONDS, 4).with(Stat.TOTEM_HEALTH, 50).with(Stat.TOTEM_POWER, 20)
            .with(Stat.TOTEM_COUNT, 1);
        var def = Totems.SHIELD;
        for (int i = 0; i < 3; i++) TOTEM.cast(world, caster, new Vector3());
        world.removeDespawned();
        int[] standing = {0};
        world.eachEntity(TotemComponent.class, (e, totem) -> {
            standing[0]++;
            assertEquals(def.lifetime() + 4, totem.lifetime);
            assertEquals(1.2f, totem.power);
            assertEquals(100 * def.healthShare() * 1.5, e.getComponent(HealthComponent.class).orElseThrow().max(), 1e-6);
        });
        assertEquals(2, standing[0], "one more than the usual one");
        assertEquals(def.lifetime() + 4, TOTEM.args(stats).get("seconds"), 1e-6);
        assertEquals(6, TOTEM.args(stats).get("defense"), 1e-6, "a fifth more than 5");
        assertEquals(4.8, Abilities.MENDING_TOTEM.args(stats).get("heal"), 1e-6);
        assertEquals(5, new PlantTotem(def).args(stats, Strength.NONE).get("defense"), 1e-6);
        assertEquals(def.lifetime(), new PlantTotem(def).args(stats, Strength.NONE).get("seconds"), 1e-6);
    }
}
