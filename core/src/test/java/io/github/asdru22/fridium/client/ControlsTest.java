package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControlsTest {
    private final ScriptedRawInput input = new ScriptedRawInput();
    private final Settings settings = new Settings();
    private final Controls controls = new Controls(settings, input);

    @Test
    void reboundActionSurvivesSaveAndLoad() {
        var store = new MemorySettingsStore();
        assertEquals(Optional.empty(), controls.rebind(Action.JUMP, Binding.key(Keys.J)));
        store.save(settings);

        var loaded = new Controls(store.load(), input);
        input.press(Keys.J);
        assertTrue(loaded.justPressed(Action.JUMP));
        assertEquals("J", loaded.label(Action.JUMP));
    }

    @Test
    void clashIsRefused() {
        assertEquals(Optional.of(Action.MOVE_UP), controls.rebind(Action.JUMP, Binding.key(Keys.W)));
        assertEquals(Action.JUMP.defaultBinding(), settings.binding(Action.JUMP));
        // Either Ctrl is the same key.
        assertEquals(Optional.of(Action.ARTEFACT_1), controls.rebind(Action.JUMP, Binding.key(Keys.CONTROL_RIGHT)));
    }

    @Test
    void windowOnlyActionMaySharePlayOnlyBinding() {
        assertEquals(Optional.empty(), controls.rebind(Action.SELL_MODIFIER, Binding.key(Keys.E)));
        assertEquals(Optional.of(Action.DETAILS_MODIFIER),
            controls.rebind(Action.SELL_MODIFIER, Binding.key(Keys.CONTROL_LEFT)));
    }

    @Test
    void defaultsClashOnlyWhereAllowed() {
        for (var a : Action.values())
            for (var b : Action.values())
                if (a != b && a.defaultBinding().equals(b.defaultBinding()))
                    assertTrue(a.mayShareWith(b), a + " and " + b);
    }

    @Test
    void justPressedFiresOncePerPress() {
        input.pressButton(Buttons.LEFT);
        assertTrue(controls.justPressed(Action.ATTACK));
        input.nextFrame();
        assertFalse(controls.justPressed(Action.ATTACK));
        assertTrue(controls.down(Action.ATTACK));
    }

    @Test
    void eitherShiftIsTheModifier() {
        input.press(Keys.SHIFT_RIGHT);
        assertTrue(controls.down(Action.SELL_MODIFIER));
        assertEquals("Shift", controls.label(Action.SELL_MODIFIER));
    }

    @Test
    void attackBarStyleSurvivesSaveAndLoad() {
        var store = new MemorySettingsStore();
        settings.attackBar = AttackBarStyle.UNDER_HERO;
        store.save(settings);
        assertEquals(AttackBarStyle.UNDER_HERO, store.load().attackBar);
    }

    @Test
    void barTextStyleSurvivesSaveAndLoad() {
        var store = new MemorySettingsStore();
        settings.barText = BarTextStyle.NONE;
        store.save(settings);
        assertEquals(BarTextStyle.NONE, store.load().barText);
    }

    @Test
    void hiddenMinimapSurvivesSaveAndLoad() {
        var store = new MemorySettingsStore();
        assertTrue(store.load().minimap);
        settings.minimap = false;
        store.save(settings);
        assertFalse(store.load().minimap);
    }

    @Test
    void pressedTellsWhatToBind() {
        assertEquals(Optional.empty(), controls.pressed());
        input.press(Keys.J);
        assertEquals(Optional.of(Binding.key(Keys.J)), controls.pressed());
        input.nextFrame();
        input.pressButton(Buttons.MIDDLE);
        assertEquals(Optional.of(Binding.button(Buttons.MIDDLE)), controls.pressed());
    }

    @Test
    void resetRestoresDefaults() {
        controls.rebind(Action.JUMP, Binding.key(Keys.J));
        controls.reset();
        assertEquals(Action.JUMP.defaultBinding(), settings.binding(Action.JUMP));
    }

    @Test
    void bindingsReadBackTheirSavedForm() {
        for (var binding : new Binding[]{Binding.key(Keys.TAB), Binding.button(Buttons.MIDDLE)})
            assertEquals(Optional.of(binding), Binding.parse(binding.save()));
        for (var bad : new String[]{"", "key:", "key:x", "wheel:1", "12"})
            assertEquals(Optional.empty(), Binding.parse(bad), bad);
    }
}
