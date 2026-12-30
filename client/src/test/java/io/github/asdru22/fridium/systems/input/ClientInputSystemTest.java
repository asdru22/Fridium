package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.Input.Buttons;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.client.ScriptedRawInput;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.combat.AttackMirror;
import io.github.asdru22.fridium.components.ability.ComboComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.ChargeStateComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.net.AttackAnswerComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.skills.ArcherSkills;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.kryo.KryoConnector;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import io.github.asdru22.fridium.components.combat.StatsComponent;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientInputSystemTest {
    /**
     * Right clicks once with {@code unlocked} learned and returns the combo being typed.
     */
    private static String comboAfterRightClick(String... unlocked) {
        var skills = new SkillsComponent(SkillTrees.of(HeroClass.ARCHER), 0);
        skills.sync(0, unlocked);
        var raw = new ScriptedRawInput();
        var combo = new ComboComponent();
        var world = new World();
        var hero = world.spawn();
        hero.addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(ComboComponent.class, combo);
        // Never connected, so what the system sends goes nowhere.
        var client = new GameClient(new KryoConnector());
        world.addSystem(new ClientInputSystem(new Controls(new Settings(), raw), client, () -> false, () -> false,
            () -> false, new IsoView(0, 0), new AttackMirror(), StatsComponent::new, skills, () -> -1, () -> 0));

        raw.pressButton(Buttons.RIGHT);
        world.update(1 / 60f);
        client.dispose();
        return combo.combo.toString();
    }

    @Test
    void noComboWithoutAnAbility() {
        assertEquals("", comboAfterRightClick());
        assertEquals("", comboAfterRightClick(ArcherSkills.LIGHT_FEET.id()));
    }

    @Test
    void rightClickStartsAComboWithAnAbility() {
        assertEquals("R", comboAfterRightClick(ArcherSkills.ARROW_RAIN.id(), ArcherSkills.LIGHT_FEET.id()));
    }

    /**
     * Left clicks once with {@code answer} already there, and returns the hero's attack bar half of 0.625 s later.
     */
    private static float readinessAfterClick(AttackAnswerComponent answer) {
        var mirror = new AttackMirror();
        var raw = new ScriptedRawInput();
        var effects = new EffectIconsComponent();
        effects.sync(new String[]{Effects.WHIRLING.id()}, new float[]{0}, new float[]{2}, new float[]{5});
        var world = new World();
        world.spawn().addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(ComboComponent.class, new ComboComponent())
            .addComponent(EffectIconsComponent.class, effects)
            .addComponent(AttackAnswerComponent.class, answer);
        var client = new GameClient(new KryoConnector());
        world.addSystem(new ClientInputSystem(new Controls(new Settings(), raw), client, () -> false, () -> false,
            () -> false, new IsoView(0, 0), mirror, () -> new StatsComponent().with(Stat.ATTACK_SPEED, 1),
            new SkillsComponent(SkillTrees.of(HeroClass.ROUGE), 0), () -> -1, () -> 0));
        raw.pressButton(Buttons.LEFT);
        world.update(0);
        client.dispose();
        mirror.tick(0.3125f);
        return mirror.readiness();
    }

    @Test
    void theAttackBarCountsTheEffectsOfTheHero() {
        assertEquals(0.5f, readinessAfterClick(new AttackAnswerComponent()), 1e-5f, "five steps of 12% faster");
    }

    /**
     * Behind a door the new screen counts its inputs from 1, while the server still names those of the last one.
     */
    @Test
    void theAttackBarIgnoresAnAnswerToTheScreenBefore() {
        var old = new AttackAnswerComponent();
        old.applied = 5010;
        var mirror = new AttackMirror();
        var raw = new ScriptedRawInput();
        var world = new World();
        world.spawn().addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(ComboComponent.class, new ComboComponent())
            .addComponent(AttackAnswerComponent.class, old);
        var client = new GameClient(new KryoConnector());
        world.addSystem(new ClientInputSystem(new Controls(new Settings(), raw), client, () -> false, () -> false,
            () -> false, new IsoView(0, 0), mirror, () -> new StatsComponent().with(Stat.ATTACK_SPEED, 1),
            new SkillsComponent(SkillTrees.of(HeroClass.ROUGE), 0), () -> -1, () -> 0));
        raw.pressButton(Buttons.LEFT);
        world.update(0);
        raw.nextFrame();
        world.update(0.25f);
        client.dispose();
        assertEquals(0.25f, mirror.readiness(), 1e-5f);
    }

    /**
     * The click that lets go of a charged Light Beam is no attack, so nothing cools down for it.
     */
    @Test
    void aClickWhileChargingStartsNoCooldown() {
        var mirror = new AttackMirror();
        var raw = new ScriptedRawInput();
        var world = new World();
        world.spawn().addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(ComboComponent.class, new ComboComponent())
            .addComponent(ChargeStateComponent.class, new ChargeStateComponent());
        var client = new GameClient(new KryoConnector());
        world.addSystem(new ClientInputSystem(new Controls(new Settings(), raw), client, () -> false, () -> false,
            () -> false, new IsoView(0, 0), mirror, () -> new StatsComponent().with(Stat.ATTACK_SPEED, 1),
            new SkillsComponent(SkillTrees.of(HeroClass.ARCHER), 0), () -> -1, () -> 0));
        raw.pressButton(Buttons.LEFT);
        world.update(0);
        client.dispose();
        assertEquals(1, mirror.readiness());
    }
}
