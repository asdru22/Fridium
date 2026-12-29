package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.content.sets.ArmorSets;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import io.github.asdru22.fridium.server.start.HeroPreset;
import io.github.asdru22.fridium.server.start.SkillPick;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The bonuses that need a system of the {@link Match} of their own, in one. The rest is in {@code SetBonusTest}.
 */
class SetBonusInMatchTest {
    private static final RoomId CAVE = RoomId.spine(1);
    private Match match;
    private Party party;

    /**
     * A paladin alone in a room, wearing {@code set}, its pieces of level 3.
     */
    private Entity wearing(ArmorSetDef set) {
        var worn = Stream.of("helmet", "chestplate", "boots")
            .map(piece -> ItemInstance.plain(Items.get(set.id() + "_" + piece), 3)).toList();
        var room = new Room(1);
        assertTrue(room.join(1, "ann-pc", "Ann").isEmpty());
        room.pick(1, HeroClass.PALADIN);
        assertTrue(room.start(1));
        party = Party.fresh(room, new HeroPreset(0, 0, 0, SkillPick.NONE, 0, worn, List.of()), new MemorySaveStore(),
            "game", 7, () -> 1000);
        party.bind(1);
        match = new Match(Place.room(CAVE, Level.parse("#####", "#.P.#", "#####"), party.route(1)), party.levelState(CAVE),
            PartySize.SOLO, new RecordingOutbox(1), new SplittableRandom(1), party.record());
        match.enter(1, party.players().get(1));
        return party.players().get(1).hero;
    }

    @Test
    void aHunterIsReadyAfterWaiting() {
        var effects = wearing(ArmorSets.HUNTER).getComponent(EffectsComponent.class).orElseThrow();
        for (int i = 0; i < 145; i++) match.tick(Network.TICK);
        assertFalse(effects.has(Effects.STEADY_AIM));
        for (int i = 0; i < 10; i++) match.tick(Network.TICK);
        assertTrue(effects.has(Effects.STEADY_AIM));
    }

    @Test
    void aTemplarIsHealedByItsAbilityAtTheLevelOfItsSet() {
        var hero = wearing(ArmorSets.TEMPLAR);
        var health = hero.getComponent(HealthComponent.class).orElseThrow();
        health.set(50);
        hero.addComponent(AbilitiesComponent.class, new AbilitiesComponent().bind("RRR", Abilities.BRACE));
        hero.getComponent(PlayerInputComponent.class).orElseThrow().combos.add("RRR");
        match.tick(Network.TICK);
        assertEquals(50 + 6 * 1.1 * 1.1, health.current(), 1e-9);
    }
}
