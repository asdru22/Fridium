package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.combat.Pace;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.combat.FoesComponent;
import io.github.asdru22.fridium.components.combat.SlowFieldComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.items.Artefacts;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.start.HeroStart;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Artefacts whose work needs systems of their own, in the systems of a real match: that they are there, in an order that
 * works.
 */
class ArtefactsInMatchTest {
    private static final int ME = 1;

    private final GameRecord record = new GameRecord();
    private final Player me = new Player("pc", "me", HeroSheet.of(HeroStart.basic(HeroClass.PALADIN)));
    private Match match;

    /**
     * A match with one hero, wearing {@code artefact} in its first slot.
     */
    private Entity wearing(ItemDef artefact) {
        record.join(ME, "pc", "me", HeroClass.PALADIN, 0);
        match = new Match(new Place(RoomId.spine(1),
            Level.parse("############", "#.....P....#", "#..........#", "############"), Map.of(), null, LevelRules.RUN),
            new LevelState(7), PartySize.SOLO, new RecordingOutbox(ME), new SplittableRandom(1), record);
        match.enter(ME, me);
        var inventory = me.sheet.inventory();
        int cell = inventory.firstFree();
        assertTrue(inventory.store(ItemInstance.plain(artefact)));
        assertTrue(inventory.move(cell, InventoryComponent.slotCell(EquipSlot.ARTEFACTS.getFirst())));
        Hero.equipmentChanged(me.hero);
        return me.hero;
    }

    private void press() {
        me.hero.getComponent(PlayerInputComponent.class).orElseThrow().artefacts |= 1;
        tick();
    }

    private void tick() {
        match.tick(Network.TICK);
    }

    private int count(Class<? extends Component> type) {
        int[] n = {0};
        match.world().each(type, c -> n[0]++);
        return n[0];
    }

    @Test
    void theHourglassSlowsAFoeInTheTickItIsUsedForFourSeconds() {
        wearing(Artefacts.HOURGLASS);
        var orc = EnemySpawner.spawn(match.world(), Enemies.ORC, 9, 2);
        press();
        assertEquals(1, count(SlowFieldComponent.class));
        assertEquals(0.5f, Pace.of(orc));
        for (int i = 0; i < 4 * Network.TICK_RATE + 10; i++) tick();
        assertEquals(0, count(SlowFieldComponent.class));
        assertEquals(1, Pace.of(orc));
    }

    @Test
    void theWolfLivesWhileTheWhistleIsWorn() {
        wearing(Artefacts.WOLF_WHISTLE);
        press();
        for (int i = 0; i < 10; i++) tick();
        assertEquals(1, count(FollowOwnerComponent.class));
        assertTrue(me.sheet.inventory().move(InventoryComponent.slotCell(EquipSlot.ARTEFACTS.getFirst()),
            me.sheet.inventory().firstFree()));
        Hero.equipmentChanged(me.hero);
        for (int i = 0; i < 5 * Network.TICK_RATE; i++) tick();
        assertEquals(0, count(FollowOwnerComponent.class));
    }

    @Test
    void theCloudCharmAndTheChampionsAmuletGetWhatTheyNeed() {
        var hero = wearing(Artefacts.CLOUD_CHARM);
        tick();
        assertEquals(1, hero.getComponent(JumpComponent.class).orElseThrow().airJumps);
        assertTrue(hero.hasComponent(FoesComponent.class));
    }
}
