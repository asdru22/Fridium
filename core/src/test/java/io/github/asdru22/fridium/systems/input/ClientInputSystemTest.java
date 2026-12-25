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
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.content.skills.ArcherSkills;
import io.github.asdru22.fridium.content.skills.CommonSkills;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.kryo.KryoConnector;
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
            () -> false, new IsoView(0, 0), new AttackMirror(), StatsComponent::new, skills, () -> -1));

        raw.pressButton(Buttons.RIGHT);
        world.update(1 / 60f);
        client.dispose();
        return combo.combo.toString();
    }

    @Test
    void noComboWithoutAnAbility() {
        assertEquals("", comboAfterRightClick());
        assertEquals("", comboAfterRightClick(CommonSkills.DAMAGE.id()));
    }

    @Test
    void rightClickStartsAComboWithAnAbility() {
        assertEquals("R", comboAfterRightClick(CommonSkills.DAMAGE.id(), ArcherSkills.ARROW_RAIN.id()));
    }
}
